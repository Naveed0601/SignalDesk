package signaldesk.gateway.controller;

import signaldesk.gateway.service.RateLimiterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/gateway")
public class StatusController {
    private final RateLimiterService rateLimiterService;

    public StatusController(RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Object>>> getHealth() {
        return Mono.just(ResponseEntity.ok(Map.of("status", "UP", "service", "rate-limiting-gateway")));
    }

    @GetMapping("/rate-limit/status")
    public Mono<ResponseEntity<Map<String, Object>>> getRateLimitStatus(ServerWebExchange exchange) {
        String clientId = getClientId(exchange);
        return rateLimiterService.getAvailableCapacity(clientId)
                .map(tokens -> ResponseEntity.ok(Map.of(
                        "status", "UP",
                        "service", "rate-limiting-gateway",
                        "clientId", clientId,
                        "capacity", rateLimiterService.getCapacity(clientId),
                        "availableTokens", tokens)));
    }

    public String getClientId(ServerWebExchange exchange) {
        String serviceName = exchange.getRequest().getHeaders().getFirst("X-Service-Name");
        if (serviceName != null && !serviceName.isBlank()) {
            return "Service: " + serviceName.trim();
        }
//        String xForwardFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
//        if (xForwardFor != null && !xForwardFor.isEmpty()) {
//            return xForwardFor.split(",")[0].trim();
//        }

        var remoteAddress = exchange.getRequest().getRemoteAddress();
        if (remoteAddress != null && remoteAddress.getHostName() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }

        return "unknown";
    }

}
