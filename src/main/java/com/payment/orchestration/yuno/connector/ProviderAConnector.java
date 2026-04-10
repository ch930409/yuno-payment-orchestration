package com.payment.orchestration.yuno.connector;

import com.payment.orchestration.yuno.model.*;
import org.springframework.stereotype.Component;
import java.util.Random;
import java.util.UUID;

@Component
public class ProviderAConnector {
    private final Random random = new Random();

    public ProviderResponse processPayment(ProviderRequest request) {
        // Simulate provider A (Card Payments)
        try {
            // Simulate network delay
            Thread.sleep(500);

            // 80% success rate for simulation
            if (random.nextInt(100) < 80) {
                return ProviderResponse.builder()
                        .success(true)
                        .transactionId(UUID.randomUUID().toString())
                        .message("Payment processed successfully by Provider A")
                        .statusCode(200)
                        .build();
            } else {
                return ProviderResponse.builder()
                        .success(false)
                        .transactionId(null)
                        .message("Provider A: Payment declined")
                        .statusCode(400)
                        .build();
            }
        } catch (InterruptedException e) {
            return ProviderResponse.builder()
                    .success(false)
                    .message("Provider A: Network timeout")
                    .statusCode(500)
                    .build();
        }
    }
}
