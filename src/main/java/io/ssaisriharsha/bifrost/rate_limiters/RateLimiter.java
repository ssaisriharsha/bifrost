package io.ssaisriharsha.bifrost.rate_limiters;

import io.ssaisriharsha.bifrost.TooManyRequestsException;

/**
 * Implementing class should return a List containing the status of req
 * as first member and no of tokens remaining as the second member.
 * */

public interface RateLimiter {
    default String constructTokenKey(String ip) {
        return "rate_limiter:"+ip+":tokens";
    }
    default String constructTimeStampKey(String ip) {
        return "rate_limiter:"+ip+":timestamp";
    }
    void limitRequest(String ip) throws TooManyRequestsException;
}
