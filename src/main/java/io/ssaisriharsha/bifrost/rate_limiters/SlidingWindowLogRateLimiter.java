package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@SuppressWarnings({"unchecked", "rawtypes"})
@Component
@ConditionalOnProperty(prefix = "rate-limiter.sliding-window-log", name = "enable", havingValue = "true", matchIfMissing = false)
public class SlidingWindowLogRateLimiter implements RateLimiter{
    private final DefaultRedisScript<List> script;
    private final RedisTemplate<String, String> redisTemplate;
    private final String timeframe;
    private final String maxReqsAllowed;
    public SlidingWindowLogRateLimiter(DefaultRedisScript<List> script,
                                       RedisTemplate<String, String> redisTemplate,
                                       @Value("${rate-limiter.sliding-window-log.properties.max-requests-allowed}")
                                       String maxReqsAllowed,
                                       @Value("${rate-limiter.sliding-window-log.properties.timeframe}")
                                       String timeframe) {
        this.script = script;
        this.redisTemplate = redisTemplate;
        this.maxReqsAllowed = maxReqsAllowed;
        this.timeframe = timeframe;
        log.info("Initializing sliding window log rate limiter.");
    }
    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        List<String> keys = List.of("rate-limiter:"+ip);
        List<String> result = redisTemplate.execute(script, keys, UUID.randomUUID().toString(), maxReqsAllowed, timeframe);
        if(result.getFirst().equals("allowed")) {
            log.info("Allowing request with ip: {}", ip);
        }
        else throw new TooManyRequestsException();
    }
}
