package com.payment.orchestration.yuno.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.TimeUnit;

@Service
public class IdempotencyService {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private static final long IDEMPOTENCY_TTL_HOURS = 24;

    public boolean isProcessed(String idempotencyKey) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(idempotencyKey));
    }

    public void markProcessed(String idempotencyKey, String paymentId) {
        redisTemplate.opsForValue().set(
                idempotencyKey,
                paymentId,
                IDEMPOTENCY_TTL_HOURS,
                TimeUnit.HOURS
        );
    }

    public String getPaymentId(String idempotencyKey) {
        return redisTemplate.opsForValue().get(idempotencyKey);
    }
}
