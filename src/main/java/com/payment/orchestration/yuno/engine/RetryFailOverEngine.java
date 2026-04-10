package com.payment.orchestration.yuno.engine;


import com.payment.orchestration.yuno.connector.ProviderAConnector;
import com.payment.orchestration.yuno.connector.ProviderBConnector;
import com.payment.orchestration.yuno.model.ProviderRequest;
import com.payment.orchestration.yuno.model.ProviderResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
public class RetryFailOverEngine {

    @Autowired
    private ProviderAConnector providerAConnector;

    @Autowired
    private ProviderBConnector providerBConnector;

    @Value("${payment.retry.max-attempts}")
    private int maxRetryAttempts;

    public ProviderResponse processWithRetry(ProviderRequest request, String preferredProvider) {
        List<String> providers = Arrays.asList(preferredProvider,
                preferredProvider.equals("PROVIDER_A") ? "PROVIDER_B" : "PROVIDER_A");

        for (int attempt = 1; attempt <= maxRetryAttempts; attempt++) {
            for (String provider : providers) {
                try {
                    log.info("Attempt {}: Trying provider {}", attempt, provider);
                    ProviderResponse response = callProvider(request, provider);

                    if (response.isSuccess()) {
                        log.info("Payment successful with provider {} on attempt {}", provider, attempt);
                        return response;
                    }

                    log.warn("Provider {} failed on attempt {}: {}", provider, attempt, response.getMessage());

                    // On failure, try next provider
                    if (provider.equals(providers.get(providers.size() - 1))) {
                        log.info("All providers failed on attempt {}, will retry if attempts remain", attempt);
                    }

                } catch (Exception e) {
                    log.error("Exception calling provider {} on attempt {}: {}", provider, attempt, e.getMessage());
                }
            }

            // Exponential backoff before next retry
            if (attempt < maxRetryAttempts) {
                long delay = (long) (Math.pow(2, attempt - 1) * 1000);
                try {
                    Thread.sleep(Math.min(delay, 5000));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        return ProviderResponse.builder()
                .success(false)
                .message("All providers failed after " + maxRetryAttempts + " attempts")
                .statusCode(500)
                .build();
    }

    private ProviderResponse callProvider(ProviderRequest request, String provider) {
        if ("PROVIDER_A".equals(provider)) {
            return providerAConnector.processPayment(request);
        } else if ("PROVIDER_B".equals(provider)) {
            return providerBConnector.processPayment(request);
        } else {
            throw new IllegalArgumentException("Unknown provider: " + provider);
        }
    }
}
