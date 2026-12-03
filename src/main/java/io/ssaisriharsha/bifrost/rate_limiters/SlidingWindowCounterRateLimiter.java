package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
@ConditionalOnProperty(prefix = "rate-limiter.sliding-window-counter", name = "enable", havingValue = "true", matchIfMissing = false)
@Component
@Slf4j
public class SlidingWindowCounterRateLimiter implements RateLimiter{
    private final DefaultRedisScript<List> script;
    private final RedisTemplate<String, String> redisTemplate;
    private final String maxRequestsAllowed;
    public SlidingWindowCounterRateLimiter(RedisTemplate<String, String> redisTemplate,
                                           DefaultRedisScript<List> script,
                                           @Value("${rate-limiter.sliding-window-counter.properties.max-requests-allowed}")
                                           String maxRequestsAllowed) {

        this.script = script;
        this.redisTemplate = redisTemplate;
        this.maxRequestsAllowed = maxRequestsAllowed;
        log.info("Initializing sliding window counter rate limiter.");
    }
    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        List<String> keys = List.of("rate-limiter:"+ip);
        List<String> res = redisTemplate.execute(script, keys, maxRequestsAllowed);
        if(res.getFirst().equals("allowed")) {
            log.info("Allowing request with ip: {}", ip);
            return;
        }
        throw new TooManyRequestsException();
    }
}
