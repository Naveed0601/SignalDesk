package signaldesk.gateway.controller;

import signaldesk.gateway.service.ClientIdResolver;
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
    private final ClientIdResolver clientIdResolver;

    public StatusController(RateLimiterService rateLimiterService, ClientIdResolver clientIdResolver) {
        this.rateLimiterService = rateLimiterService;
        this.clientIdResolver = clientIdResolver;
    }

    @GetMapping("/health")
    public Mono<ResponseEntity<Map<String, Object>>> getHealth() {
        return Mono.just(ResponseEntity.ok(Map.of("status", "UP", "service", "rate-limiting-gateway")));
    }

    @GetMapping("/rate-limit/status")
    public Mono<ResponseEntity<Map<String, Object>>> getRateLimitStatus(ServerWebExchange exchange) {
        String clientId = clientIdResolver.resolve(exchange.getRequest());
        return rateLimiterService.getAvailableCapacity(clientId)
                .map(tokens -> ResponseEntity.ok(Map.of(
                        "status", "UP",
                        "service", "rate-limiting-gateway",
                        "clientId", clientId,
                        "capacity", rateLimiterService.getCapacity(clientId),
                        "availableTokens", tokens)));
    }

}
