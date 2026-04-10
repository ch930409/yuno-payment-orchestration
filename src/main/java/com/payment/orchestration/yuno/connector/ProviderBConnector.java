package com.payment.orchestration.yuno.connector;

import com.payment.orchestration.yuno.model.*;
import org.springframework.stereotype.Component;
import java.util.Random;
import java.util.UUID;
@Component
public class ProviderBConnector {
    private final Random random = new Random();

    public ProviderResponse processPayment(ProviderRequest request) {
        // Simulate provider B (UPI Payments)
        try {
            Thread.sleep(500);

            if (random.nextInt(100) < 85) {
                return ProviderResponse.builder()
                        .success(true)
                        .transactionId(UUID.randomUUID().toString())
                        .message("Payment processed successfully by Provider B")
                        .statusCode(200)
                        .build();
            } else {
                return ProviderResponse.builder()
                        .success(false)
                        .transactionId(null)
                        .message("Provider B: Payment failed")
                        .statusCode(400)
                        .build();
            }
        } catch (InterruptedException e) {
            return ProviderResponse.builder()
                    .success(false)
                    .message("Provider B: Network error")
                    .statusCode(500)
                    .build();
        }
    }
}
