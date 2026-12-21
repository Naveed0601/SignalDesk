
package signaldesk.gateway.filter;

import org.springframework.http.HttpHeaders;
import signaldesk.gateway.service.RateLimitResult;
import signaldesk.gateway.service.RateLimiterService;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
public class TokenBucketRateLimiterFilter
        extends AbstractGatewayFilterFactory<TokenBucketRateLimiterFilter.Config> {

    private final RateLimiterService rateLimiterService;

    public TokenBucketRateLimiterFilter(
            RateLimiterService rateLimiterService) {
        this.rateLimiterService = rateLimiterService;
    }

    @Override
    public TokenBucketRateLimiterFilter.Config newConfig() {
        return new Config();
    }

    @Override
    public GatewayFilter apply(Config config) {

        return (exchange, chain) -> {

            ServerHttpRequest request = exchange.getRequest();
            ServerHttpResponse response = exchange.getResponse();

            String clientId = getClientId(request);

            RateLimitResult result =
                    rateLimiterService.tryConsume(clientId);

            response.getHeaders().set(
                    "X-RateLimit-Limit",
                    String.valueOf(rateLimiterService.getCapacity(clientId))
            );

            response.getHeaders().set(
                    "X-RateLimit-Remaining",
                    String.valueOf(result.remaining())
            );

            if (!result.allowed()) {

                response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);

                response.getHeaders().set(
                        HttpHeaders.RETRY_AFTER,
                        "1"
                );

                String errorBody = String.format(
                        "{\"error\":\"Rate Limiter Exceeded\",\"clientId\":\"%s\"}",
                        clientId
                );

                return response.writeWith(
                        Mono.just(
                                response.bufferFactory().wrap(
                                        errorBody.getBytes(StandardCharsets.UTF_8)
                                )
                        )
                );
            }

            return chain.filter(exchange);
        };
    }

    public String getClientId(ServerHttpRequest request) {

        String xForwardFor =
                request.getHeaders().getFirst("X-Forwarded-For");

        if (xForwardFor != null && !xForwardFor.isEmpty()) {
            return xForwardFor.split(",")[0].trim();
        }

        var remoteAddress = request.getRemoteAddress();

        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }

        return "unknown";
    }

    public static class Config {
    }
}
