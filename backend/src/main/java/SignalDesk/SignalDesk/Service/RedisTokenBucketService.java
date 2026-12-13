package SignalDesk.SignalDesk.Service;

import SignalDesk.SignalDesk.Config.RateLimiterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;

// store token bucket state in Redis
// manage tokens per client
// handle token refill based on time
// provide rate limiting logic
@Service
@RequiredArgsConstructor
public class RedisTokenBucketService {
    private final JedisPool jedisPool;

    private final RateLimiterProperties rateLimiterProperties;

    private final String TOKEN_KEY_PREFIX = "RATE_LIMITER:TOKENS:";
    private static final String LAST_REFIL_KEY_PREFIX = "RATE_LIMITER:LAST_REFIL:";

    public boolean isAllowed(String clientId) {
        String tokenKey = TOKEN_KEY_PREFIX + clientId;
        try(Jedis jedis = jedisPool.getResource()) {
            refillTokens(clientId, jedis);

            String token = jedis.get(tokenKey);

            long currentTokens = token != null ? Long.parseLong(token) : rateLimiterProperties.getCapacity();

            if(currentTokens <= 0) return false;


            long descremented = jedis.decr(tokenKey);
            return descremented >= 0;
        }
    }

    public long getCapacity(String clientId) {
        return rateLimiterProperties.getCapacity();
    }

    public long getAvailableCapacity(String clientId) {
        String tokenKey = TOKEN_KEY_PREFIX + clientId;

        try(Jedis jedis = jedisPool.getResource()) {
            refillTokens(clientId, jedis);
            String token = jedis.get(tokenKey);
            return  token != null ? Long.parseLong(token) : rateLimiterProperties.getCapacity();
        }
    }

    public void refillTokens(String clientId, Jedis jedis) {
          String tokenKey = TOKEN_KEY_PREFIX + clientId;
          String lastRefilKey = LAST_REFIL_KEY_PREFIX + clientId;

          long now = System.currentTimeMillis();
          String lastRefilStr = jedis.get(lastRefilKey);

          if(lastRefilStr == null) {
              jedis.set(tokenKey, String.valueOf(rateLimiterProperties.getCapacity()));
              jedis.set(lastRefilKey, String.valueOf(now));
              return;
          }

          long lastRefillTime =  Long.parseLong(lastRefilStr);
          long elaspedTime = now - lastRefillTime;

          if(elaspedTime <= 0) return ;

          long tokenToAdd = (elaspedTime * rateLimiterProperties.getCapacity()) / 1000;
          if(tokenToAdd <= 0) return ;

          String tokenStr = jedis.get(tokenKey);

          long currentTokens = tokenStr != null ? Long.parseLong(tokenStr) : rateLimiterProperties.getCapacity();
          long newTokens = Math.min(rateLimiterProperties.getCapacity(), currentTokens + tokenToAdd);
          jedis.set(tokenKey, String.valueOf(newTokens));
          jedis.set(lastRefilKey, String.valueOf(now));

          return;
    }
}

