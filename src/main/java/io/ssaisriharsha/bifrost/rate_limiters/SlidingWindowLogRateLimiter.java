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
import java.util.UUID;

@Slf4j
@SuppressWarnings({"unchecked", "rawtypes"})
@Component
@ConditionalOnProperty(prefix = BifrostConstants.Properties.SLIDING_WINDOW_LOG_PREFIX,
		name = BifrostConstants.Properties.RATE_LIMITER_ENABLE, havingValue = "true", matchIfMissing = false)
public class SlidingWindowLogRateLimiter implements RateLimiter{
    private final DefaultRedisScript<List> script;
    private final RedisTemplate<String, String> redisTemplate;
    private final String timeframe;
    private final String maxReqsAllowed;
    public SlidingWindowLogRateLimiter(DefaultRedisScript<List> script,
                                       RedisTemplate<String, String> redisTemplate,
                                       @Value("${" + BifrostConstants.Properties.SLIDING_WINDOW_LOG_MAX_REQUESTS_ALLOWED + "}")
                                       String maxReqsAllowed,
                                       @Value("${" + BifrostConstants.Properties.SLIDING_WINDOW_LOG_TIMEFRAME + "}")
                                       String timeframe) {
        this.script = script;
        this.redisTemplate = redisTemplate;
        this.maxReqsAllowed = maxReqsAllowed;
        this.timeframe = timeframe;
        log.info(BifrostConstants.Messages.INIT_SLIDING_WINDOW_LOG_LOG);
    }
    @Override
    public void limitRequest(String ip) throws TooManyRequestsException {
        List<String> keys = List.of(BifrostConstants.Redis.SLIDING_WINDOW_KEY_PREFIX + ip);
        List<String> result = redisTemplate.execute(script, keys, UUID.randomUUID().toString(), maxReqsAllowed, timeframe);
        if(result.getFirst().equals(BifrostConstants.RateLimit.SCRIPT_STATUS_ALLOWED)) {
            log.info(BifrostConstants.Messages.ALLOW_SLIDING_WINDOW_LOG_LOG, ip);
        }
        else throw new TooManyRequestsException();
    }
}
