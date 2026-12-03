package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
@ConditionalOnProperty(prefix = "rate-limiter.fixed-time-window", name = "enable", havingValue = "true")
public class FixedTimeWindowRateLimiter implements RateLimiter{
    private final RedisTemplate<String, String> redisTemplate;
    private final DefaultRedisScript<List> redisScript;
    private final String maxRequestsAllowed;
    public FixedTimeWindowRateLimiter(RedisTemplate<String, String> redisTemplate,
                                      DefaultRedisScript<List> redisScript,
                                      @Value("${rate-limiter.fixed-time-window.properties.max-requests-allowed}")
                                      String maxRequestsAllowed) {
        this.redisScript = redisScript;
        this.redisTemplate = redisTemplate;
        this.maxRequestsAllowed = maxRequestsAllowed;
        log.info("Initializing fixed time window rate limiter.");
    }
    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        List<String> keys = List.of("rate_limiter:"+ip);
        List<String> result = redisTemplate.execute(redisScript, keys, maxRequestsAllowed);
        if(result.getFirst().equals("allowed")) {
            log.debug("Allowing request with ip:{}", ip);
        }
        else throw new TooManyRequestsException();
    }
}
