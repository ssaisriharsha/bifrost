package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.BifrostConstants;
import io.ssaisriharsha.bifrost.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@SuppressWarnings({"rawtypes", "unchecked"})
@ConditionalOnProperty(prefix = BifrostConstants.Properties.SLIDING_WINDOW_COUNTER_PREFIX,
		name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true", matchIfMissing = false)
@Component
@Slf4j
public class SlidingWindowCounterRateLimiter implements RateLimiter{
    private final DefaultRedisScript<List> script;
    private final RedisTemplate<String, String> redisTemplate;
    private final String maxRequestsAllowed;
    public SlidingWindowCounterRateLimiter(RedisTemplate<String, String> redisTemplate,
                                           DefaultRedisScript<List> script,
                                           @Value("${" + BifrostConstants.Properties.SLIDING_WINDOW_COUNTER_MAX_REQUESTS_ALLOWED + "}")
                                           String maxRequestsAllowed) {

        this.script = script;
        this.redisTemplate = redisTemplate;
        this.maxRequestsAllowed = maxRequestsAllowed;
        log.info(BifrostConstants.Messages.INIT_SLIDING_WINDOW_COUNTER_LOG);
    }
    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        List<String> keys = List.of(BifrostConstants.Redis.SLIDING_WINDOW_KEY_PREFIX + ip);
        List<String> res = redisTemplate.execute(script, keys, maxRequestsAllowed);
        if(res.getFirst().equals(BifrostConstants.RateLimit.SCRIPT_STATUS_ALLOWED)) {
            log.info(BifrostConstants.Messages.ALLOW_SLIDING_WINDOW_LOG_LOG, ip);
            return;
        }
        throw new TooManyRequestsException();
    }
}
