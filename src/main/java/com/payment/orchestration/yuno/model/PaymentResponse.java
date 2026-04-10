package com.payment.orchestration.yuno.model;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private String paymentId;
    private String status;
    private String message;
    private String provider;
    private Double amount;
    private String currency;
    private LocalDateTime timestamp;
}
