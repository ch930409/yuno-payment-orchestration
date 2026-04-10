package com.payment.orchestration.yuno.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {
    private String idempotencyKey;
    private Double amount;
    private String currency;
    private String paymentMethod;
    private CardDetails cardDetails;
    private UpiDetails upiDetails;
}
