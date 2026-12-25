package signaldesk.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimiterProperties {
    private long capacity = 10;

    private long refillRate = 5;

    private String apiServerUrl = "http://localhost:8080";

    private int timeout = 5000;

    private Map<String, String> apiKeys = new HashMap<>();
}
