package signaldesk.gateway.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import signaldesk.gateway.config.RateLimiterProperties;

@Component
@RequiredArgsConstructor
public class ClientIdResolver {
    private final RateLimiterProperties properties;

    public String resolve(ServerHttpRequest request) {
        String apiKey = request.getHeaders().getFirst("X-Api-Key");

        for (var entry : properties.getApiKeys().entrySet()) {
            if (entry.getValue().equals(apiKey)) {
                return "Service: " + entry.getKey();
            }
        }

        var remoteAddress = request.getRemoteAddress();

        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }

        return "unknown";
    }
}
