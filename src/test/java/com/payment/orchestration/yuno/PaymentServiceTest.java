package com.payment.orchestration.yuno;


import com.payment.orchestration.yuno.entity.Payment;
import com.payment.orchestration.yuno.model.CardDetails;
import com.payment.orchestration.yuno.model.PaymentRequest;
import com.payment.orchestration.yuno.model.PaymentResponse;
import com.payment.orchestration.yuno.model.UpiDetails;
import com.payment.orchestration.yuno.repository.PaymentRepository;
import com.payment.orchestration.yuno.service.IdempotencyService;
import com.payment.orchestration.yuno.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrchestrationServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private IdempotencyService idempotencyService;

    @InjectMocks
    private PaymentService  orchestrationService;

    private PaymentRequest validCardRequest;

    private PaymentRequest validUpiRequest;

    @BeforeEach
    void setUp() {
        validCardRequest = PaymentRequest.builder()
                .idempotencyKey("test-key-1")
                .amount(100.0)
                .currency("USD")
                .paymentMethod("CARD")
                .cardDetails(CardDetails.builder()
                        .cardNumber("4111111111111111")
                        .expiryMonth("12")
                        .expiryYear("2025")
                        .cvv("123")
                        .cardHolderName("Test User")
                        .build())
                .build();

        validUpiRequest = PaymentRequest.builder()
                .idempotencyKey("test-key-2")
                .amount(50.0)
                .currency("INR")
                .paymentMethod("UPI")
                .upiDetails(UpiDetails.builder()
                        .upiId("user@okhdfcbank")
                        .build())
                .build();
    }

    @Test
    void testCreatePayment_Success_Card() {
        when(idempotencyService.isProcessed(anyString())).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentResponse response = orchestrationService.createPayment(validCardRequest);

        assertNotNull(response);
        assertNotNull(response.getPaymentId());
        assertEquals("PROCESSING", response.getStatus());
    }

    @Test
    void testIdempotency_DuplicateRequest() {
        String idempotencyKey = "duplicate-key";
        Payment existingPayment = Payment.builder()
                .id("existing-id")
                .idempotencyKey(idempotencyKey)
                .amount(100.0)
                .status("SUCCESS")
                .build();

        when(idempotencyService.isProcessed(idempotencyKey)).thenReturn(true);
        when(idempotencyService.getPaymentId(idempotencyKey)).thenReturn("existing-id");
        when(paymentRepository.findById("existing-id")).thenReturn(Optional.of(existingPayment));

        PaymentRequest request = PaymentRequest.builder()
                .idempotencyKey(idempotencyKey)
                .amount(100.0)
                .currency("USD")
                .paymentMethod("CARD")
                .build();

        PaymentResponse response = orchestrationService.createPayment(request);

        assertEquals("SUCCESS", response.getStatus());
        assertEquals("existing-id", response.getPaymentId());
        verify(paymentRepository, times(1)).findById("existing-id");
    }

    @Test
    void testGetPayment_Success() {
        String paymentId = "test-payment-id";
        Payment payment = Payment.builder()
                .id(paymentId)
                .amount(100.0)
                .currency("USD")
                .status("SUCCESS")
                .provider("PROVIDER_A")
                .build();

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));

        PaymentResponse response = orchestrationService.getPayment(paymentId);

        assertNotNull(response);
        assertEquals(paymentId, response.getPaymentId());
        assertEquals("SUCCESS", response.getStatus());
    }

    @Test
    void testGetPayment_NotFound() {
        String paymentId = "non-existent-id";
        when(paymentRepository.findById(paymentId)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> {
            orchestrationService.getPayment(paymentId);
        });
    }
}
