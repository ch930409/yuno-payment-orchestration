package com.payment.orchestration.yuno.router;


import com.payment.orchestration.yuno.exception.InvalidPaymentMethodException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RoutingEngine {

    @Value("${payment.routing.card-provider}")
    private String cardProvider;

    @Value("${payment.routing.upi-provider}")
    private String upiProvider;

    public String routePayment(String paymentMethod) {
        if ("CARD".equalsIgnoreCase(paymentMethod)) {
            return cardProvider;
        } else if ("UPI".equalsIgnoreCase(paymentMethod)) {
            return upiProvider;
        } else {
            throw new InvalidPaymentMethodException("Unsupported payment method: " + paymentMethod);
        }
    }
}