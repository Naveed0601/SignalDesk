package signaldesk.gateway.service;

import signaldesk.gateway.config.RateLimiterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RedisTokenBucketService {
    private final JedisPool jedisPool;

    private final RateLimiterProperties rateLimiterProperties;

    private final String TOKEN_KEY_PREFIX = "RATE_LIMITER:TOKENS:";
    private static final String LAST_REFIL_KEY_PREFIX = "RATE_LIMITER:LAST_REFIL:";

    public boolean isAllowed(String clientId) {
        String tokenKey = TOKEN_KEY_PREFIX + clientId;
        try (Jedis jedis = jedisPool.getResource()) {
            refillTokens(clientId, jedis);

            String token = jedis.get(tokenKey);

            long currentTokens = token != null ? Long.parseLong(token) : rateLimiterProperties.getCapacity();

            if (currentTokens <= 0) return false;
            long descremented = jedis.decr(tokenKey);
            return descremented >= 0;
        }
    }

    public long getCapacity(String clientId) {
        return rateLimiterProperties.getCapacity();
    }

    public long getAvailableCapacity(String clientId) {
        String tokenKey = TOKEN_KEY_PREFIX + clientId;

        try (Jedis jedis = jedisPool.getResource()) {
            refillTokens(clientId, jedis);
            String token = jedis.get(tokenKey);
            return token != null ? Long.parseLong(token) : rateLimiterProperties.getCapacity();
        }
    }

    public void refillTokens(String clientId, Jedis jedis) {
        String tokenKey = TOKEN_KEY_PREFIX + clientId;
        String lastRefilKey = LAST_REFIL_KEY_PREFIX + clientId;

        long now = System.currentTimeMillis();
        long capacity = rateLimiterProperties.getCapacity();
        long refillRate = rateLimiterProperties.getRefillRate();

        long expiry = (long) Math.ceil((double) capacity / refillRate);
        String lastRefilStr = jedis.get(lastRefilKey);

        if (lastRefilStr == null) {

            jedis.setex(
                    tokenKey,
                    expiry,
                    String.valueOf(capacity)
            );

            jedis.setex(
                    lastRefilStr,
                    expiry,
                    String.valueOf(now)
            );

            return;
        }

        long lastRefillTime = Long.parseLong(lastRefilStr);
        long elaspedTime = now - lastRefillTime;

        if (elaspedTime <= 0) return;

        long tokenToAdd = (elaspedTime * rateLimiterProperties.getRefillRate()) / 1000;
        if (tokenToAdd <= 0) return;

        String tokenStr = jedis.get(tokenKey);

        long currentTokens = tokenStr != null ? Long.parseLong(tokenStr) : rateLimiterProperties.getCapacity();
        long newTokens = Math.min(
                capacity,
                currentTokens + tokenToAdd
        );

        jedis.setex(
                tokenKey,
                expiry,
                String.valueOf(newTokens)
        );

        jedis.setex(
                lastRefilKey,
                expiry,
                String.valueOf(now)
        );

        return;
    }
}

