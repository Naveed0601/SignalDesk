package signaldesk.gateway.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimiterService {
    private final RedisTokenBucketService redisTokenBucketService;

    public RateLimitResult tryConsume(String clientId) {
        return redisTokenBucketService.tryConsume(clientId);
    }


    public long getCapacity(String clientId) {
        return redisTokenBucketService.getCapacity(clientId);
    }

    public long getAvailableCapacity(String clientId) {
        return redisTokenBucketService.getAvailableCapacity(clientId);
    }


}
