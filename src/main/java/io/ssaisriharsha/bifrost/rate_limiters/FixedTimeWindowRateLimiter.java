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

@Component
@Slf4j
@SuppressWarnings({"rawtypes", "unchecked"})
@ConditionalOnProperty(prefix = BifrostConstants.Properties.FIXED_TIME_WINDOW_PREFIX,
		name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true")
public class FixedTimeWindowRateLimiter implements RateLimiter{
    private final RedisTemplate<String, String> redisTemplate;
    private final DefaultRedisScript<List> redisScript;
    private final String maxRequestsAllowed;
    public FixedTimeWindowRateLimiter(RedisTemplate<String, String> redisTemplate,
                                      DefaultRedisScript<List> redisScript,
                                      @Value("${" + BifrostConstants.Properties.FIXED_TIME_WINDOW_MAX_REQUESTS_ALLOWED + "}")
                                      String maxRequestsAllowed) {
        this.redisScript = redisScript;
        this.redisTemplate = redisTemplate;
        this.maxRequestsAllowed = maxRequestsAllowed;
        log.info(BifrostConstants.Messages.INIT_FIXED_TIME_WINDOW_LOG);
    }
    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        List<String> keys = List.of(BifrostConstants.Redis.RATE_LIMITER_KEY_PREFIX + ip);
        List<String> result = redisTemplate.execute(redisScript, keys, maxRequestsAllowed);
        if(result.getFirst().equals(BifrostConstants.RateLimit.SCRIPT_STATUS_ALLOWED)) {
            log.debug(BifrostConstants.Messages.ALLOW_FIXED_TIME_WINDOW_LOG, ip);
        }
        else throw new TooManyRequestsException();
    }
}
