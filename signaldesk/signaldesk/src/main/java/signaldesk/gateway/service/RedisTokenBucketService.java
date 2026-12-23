package signaldesk.gateway.service;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import reactor.core.publisher.Mono;
import signaldesk.gateway.config.RateLimiterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedisTokenBucketService {

    private final ReactiveStringRedisTemplate redisTemplate;
    private final RateLimiterProperties rateLimiterProperties;

    private static final String TOKEN_KEY_PREFIX =
            "RATE_LIMITER:TOKENS:";

    private static final String LAST_REFIL_KEY_PREFIX =
            "RATE_LIMITER:LAST_REFIL:";

    private DefaultRedisScript<List> tokenBucketScript;

    @PostConstruct
    public void loadLuaScript() throws IOException {

        ClassPathResource resource =
                new ClassPathResource("scripts/token_bucket.lua");

        String script =
                resource.getContentAsString(StandardCharsets.UTF_8);

        tokenBucketScript = new DefaultRedisScript<>();
        tokenBucketScript.setScriptText(script);
        tokenBucketScript.setResultType(List.class);
    }

    public Mono<RateLimitResult> tryConsume(String clientId) {

        String tokenKey = TOKEN_KEY_PREFIX + clientId;
        String lastRefilKey = LAST_REFIL_KEY_PREFIX + clientId;

        long capacity = rateLimiterProperties.getCapacity();
        long refillRate = rateLimiterProperties.getRefillRate();

        long expiry = (long) Math.ceil(
                (double) capacity / refillRate
        );

        List<String> keys = List.of(
                tokenKey,
                lastRefilKey
        );

        String[] args = {
                String.valueOf(capacity),
                String.valueOf(refillRate),
                String.valueOf(expiry)
        };

        return redisTemplate.execute(
                        tokenBucketScript,
                        keys,
                        (Object[]) args
                )
                .single()
                .map(reply -> {

                    boolean allowed =
                            Long.parseLong(
                                    String.valueOf(reply.get(0))
                            ) == 1L;

                    long remaining =
                            Long.parseLong(
                                    String.valueOf(reply.get(1))
                            );

                    return new RateLimitResult(allowed, remaining);
                }).onErrorResume(e -> {
                    log.warn("Redis failed, allowing request: {}", e.toString());
                    return Mono.just(new RateLimitResult(true, capacity));
                });
    }

    public long getCapacity(String clientId) {
        return rateLimiterProperties.getCapacity();
    }

    public Mono<Long> getAvailableCapacity(String clientId) {

        String tokenKey = TOKEN_KEY_PREFIX + clientId;

        return redisTemplate.opsForValue()
                .get(tokenKey)
                .map(token -> (long) Double.parseDouble(token))
                .defaultIfEmpty(rateLimiterProperties.getCapacity());
    }
}