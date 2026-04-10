package com.payment.orchestration.yuno.model;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderRequest {
    private String paymentId;
    private Double amount;
    private String currency;
    private Object paymentDetails;
}
