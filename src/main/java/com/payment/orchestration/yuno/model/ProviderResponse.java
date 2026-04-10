package com.payment.orchestration.yuno.model;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderResponse {
    private boolean success;
    private String transactionId;
    private String message;
    private Integer statusCode;
}