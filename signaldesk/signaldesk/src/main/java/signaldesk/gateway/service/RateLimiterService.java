package signaldesk.gateway.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class RateLimiterService {
    private final RedisTokenBucketService redisTokenBucketService;

    public Mono<RateLimitResult> tryConsume(String clientId) {
        return redisTokenBucketService.tryConsume(clientId);
    }


    public long getCapacity(String clientId) {
        return redisTokenBucketService.getCapacity(clientId);
    }

    public Mono<Long> getAvailableCapacity(String clientId) {
        return redisTokenBucketService.getAvailableCapacity(clientId);
    }


}
