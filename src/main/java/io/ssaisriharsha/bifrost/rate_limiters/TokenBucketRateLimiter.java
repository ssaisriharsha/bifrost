package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@SuppressWarnings({"rawtypes", "unchecked"})
@Slf4j
@ConditionalOnProperty(prefix = "rate-limiter.token-bucket", name = "enable", havingValue = "true")
public class TokenBucketRateLimiter implements RateLimiter {
    public final RedisTemplate<String, String> redisTemplate;
    public final DefaultRedisScript<List> script;
    public final String refillRate;
    public final String capacity;

    public TokenBucketRateLimiter(RedisTemplate<String, String> redisTemplate,
                                  DefaultRedisScript<List> script,
                                  @Value("${rate-limiter.token-bucket.properties.capacity}") String capacity,
                                  @Value("${rate-limiter.token-bucket.properties.refill-rate}") String refillRate) {
        this.redisTemplate = redisTemplate;
        this.script = script;
        this.capacity = capacity;
        this.refillRate = refillRate;
        log.info("Initializing token bucket rate limiter");
    }

    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        String tokensKey = constructTokenKey(ip);
        String timeStampKey = constructTimeStampKey(ip);
        List<String> keys = List.of(tokensKey, timeStampKey);
        List<String> result = redisTemplate.execute(script, keys,
                refillRate, capacity, String.valueOf(Instant.now().getEpochSecond()));

        String status = result.getFirst();
        if(status.equals("allowed")) log.debug("Allowing request with ip:{}, remaining tokens:{}", ip, result.getLast());
        else throw new TooManyRequestsException();
    }
}
