package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.BifrostConstants;
import io.ssaisriharsha.bifrost.TooManyRequestsException;

/**
 * Implementing class should return a List containing the status of req
 * as first member and no of tokens remaining as the second member.
 * */

public interface RateLimiter {
    default String constructTokenKey(String ip) {
        return BifrostConstants.Redis.RATE_LIMITER_KEY_PREFIX + ip + BifrostConstants.Redis.TOKEN_KEY_SUFFIX;
    }
    default String constructTimeStampKey(String ip) {
        return BifrostConstants.Redis.RATE_LIMITER_KEY_PREFIX + ip + BifrostConstants.Redis.TIMESTAMP_KEY_SUFFIX;
    }
    void limitRequest(String ip) throws TooManyRequestsException;
}
