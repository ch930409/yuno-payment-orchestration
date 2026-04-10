package com.payment.orchestration.yuno.service;
import com.payment.orchestration.yuno.entity.Payment;
import com.payment.orchestration.yuno.model.*;
import com.payment.orchestration.yuno.engine.RetryFailOverEngine;
import com.payment.orchestration.yuno.repository.PaymentRepository;
import com.payment.orchestration.yuno.router.RoutingEngine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Slf4j
public class PaymentService {
    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private IdempotencyService idempotencyService;

    @Autowired
    private RoutingEngine routingEngine;

    @Autowired
    private RetryFailOverEngine retryFailoverEngine;

    @Transactional
    public PaymentResponse createPayment(PaymentRequest request) {
        // 1. Idempotency Check
        if (idempotencyService.isProcessed(request.getIdempotencyKey())) {
            String existingPaymentId = idempotencyService.getPaymentId(request.getIdempotencyKey());
            Payment existingPayment = paymentRepository.findById(existingPaymentId)
                    .orElseThrow(() -> new RuntimeException("Payment not found"));
            log.info("Duplicate request detected for key: {}", request.getIdempotencyKey());
            return mapToResponse(existingPayment);
        }

        // 2. Create Payment Record
        String paymentId = UUID.randomUUID().toString();
        Payment payment = Payment.builder()
                .id(paymentId)
                .idempotencyKey(request.getIdempotencyKey())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .status("PENDING")
                .retryCount(0)
                .createdAt(LocalDateTime.now())
                .build();

        // Extract payment details based on method
        if ("CARD".equals(request.getPaymentMethod()) && request.getCardDetails() != null) {
            String last4 = request.getCardDetails().getCardNumber()
                    .substring(Math.max(0, request.getCardDetails().getCardNumber().length() - 4));
            payment.setCardLast4(last4);
        } else if ("UPI".equals(request.getPaymentMethod()) && request.getUpiDetails() != null) {
            payment.setUpiId(request.getUpiDetails().getUpiId());
        }

        payment = paymentRepository.save(payment);

        // 3. Route to Provider
        String provider = routingEngine.routePayment(request.getPaymentMethod());
        payment.setProvider(provider);
        payment.setStatus("PROCESSING");
        paymentRepository.save(payment);

        // 4. Prepare Provider Request
        ProviderRequest providerRequest = ProviderRequest.builder()
                .paymentId(paymentId)
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentDetails(request.getPaymentMethod().equals("CARD") ?
                        request.getCardDetails() : request.getUpiDetails())
                .build();

        // 5. Process with Retry & Failover
        ProviderResponse providerResponse = retryFailoverEngine.processWithRetry(providerRequest, provider);

        // 6. Update Payment Status
        if (providerResponse.isSuccess()) {
            payment.setStatus("SUCCESS");
            payment.setCompletedAt(LocalDateTime.now());
            log.info("Payment {} completed successfully", paymentId);
        } else {
            payment.setStatus("FAILED");
            payment.setFailureReason(providerResponse.getMessage());
            log.error("Payment {} failed: {}", paymentId, providerResponse.getMessage());
        }

        payment.setUpdatedAt(LocalDateTime.now());
        paymentRepository.save(payment);

        // 7. Mark Idempotency
        idempotencyService.markProcessed(request.getIdempotencyKey(), paymentId);

        return mapToResponse(payment);
    }

    public PaymentResponse getPayment(String paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new RuntimeException("Payment not found with id: " + paymentId));
        return mapToResponse(payment);
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .status(payment.getStatus())
                .message(payment.getStatus().equals("SUCCESS") ?
                        "Payment processed successfully" :
                        payment.getFailureReason() != null ? payment.getFailureReason() : "Payment " + payment.getStatus().toLowerCase())
                .provider(payment.getProvider())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .timestamp(LocalDateTime.now())
                .build();
    }
}
