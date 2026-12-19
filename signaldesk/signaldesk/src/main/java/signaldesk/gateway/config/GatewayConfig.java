package signaldesk.gateway.config;

import org.springframework.retry.annotation.EnableRetry;
import signaldesk.gateway.filter.TokenBucketRateLimiterFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRetry
public class GatewayConfig {
    private final RateLimiterProperties rateLimiterProperties;
    private final TokenBucketRateLimiterFilter tokenBucketRateLimiterFilter;

    public GatewayConfig(RateLimiterProperties rateLimiterProperties, TokenBucketRateLimiterFilter filter) {
        this.rateLimiterProperties = rateLimiterProperties;
        this.tokenBucketRateLimiterFilter = filter;
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("api-route", r -> r
                        .path("/api/**")
                        .filters(f -> f
                                .filter(tokenBucketRateLimiterFilter.apply(
                                        new TokenBucketRateLimiterFilter.Config()
                                ))
                        )
                        .uri(rateLimiterProperties.getApiServerUrl())
                )
                .build();
    }
}
