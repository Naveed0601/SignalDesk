package signaldesk.gateway.service;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import signaldesk.gateway.config.RateLimiterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedisTokenBucketService {

    private final JedisPool jedisPool;
    private final RateLimiterProperties rateLimiterProperties;

    private static final String TOKEN_KEY_PREFIX =
            "RATE_LIMITER:TOKENS:";

    private static final String LAST_REFIL_KEY_PREFIX =
            "RATE_LIMITER:LAST_REFIL:";

    private String tokenBucketScript;

    @PostConstruct
    public void loadLuaScript() throws IOException {

        ClassPathResource resource =
                new ClassPathResource("scripts/token_bucket.lua");

        tokenBucketScript =
                resource.getContentAsString(StandardCharsets.UTF_8);
    }

    public RateLimitResult tryConsume(String clientId) {

        String tokenKey = TOKEN_KEY_PREFIX + clientId;
        String lastRefilKey = LAST_REFIL_KEY_PREFIX + clientId;

        long capacity = rateLimiterProperties.getCapacity();
        long refillRate = rateLimiterProperties.getRefillRate();

        long expiry = (long) Math.ceil(
                (double) capacity / refillRate
        );

        try (Jedis jedis = jedisPool.getResource()) {

            List<String> keys = List.of(
                    tokenKey,
                    lastRefilKey
            );

            List<String> args = List.of(
                    String.valueOf(capacity),
                    String.valueOf(refillRate),
                    String.valueOf(expiry)
            );

            List<?> reply = (List<?>) jedis.eval(
                    tokenBucketScript,
                    keys,
                    args
            );

            boolean allowed =
                    ((Number) reply.get(0)).longValue() == 1L;

            long remaining =
                    ((Number) reply.get(1)).longValue();

            return new RateLimitResult(allowed, remaining);
        }
    }

    public long getCapacity(String clientId) {
        return rateLimiterProperties.getCapacity();
    }

    public long getAvailableCapacity(String clientId) {

        String tokenKey = TOKEN_KEY_PREFIX + clientId;

        try (Jedis jedis = jedisPool.getResource()) {

            String token = jedis.get(tokenKey);

            return token != null
                    ? (long) Double.parseDouble(token)
                    : rateLimiterProperties.getCapacity();
        }
    }
}