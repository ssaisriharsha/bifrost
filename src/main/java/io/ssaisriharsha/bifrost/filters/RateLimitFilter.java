package io.ssaisriharsha.bifrost.filters;

import io.ssaisriharsha.bifrost.TooManyRequestsException;
import io.ssaisriharsha.bifrost.rate_limiters.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

@Component
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {
    private final RateLimiter rateLimiter;
    private final HandlerExceptionResolver resolver;
    public RateLimitFilter(RateLimiter rateLimiter,
                           @Qualifier("handlerExceptionResolver")
                           HandlerExceptionResolver resolver) {
        this.resolver = resolver;
        this.rateLimiter = rateLimiter;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String ip = request.getRemoteAddr();
        try {
            rateLimiter.limitRequest(ip);
            filterChain.doFilter(request, response);
        } catch (TooManyRequestsException e) {
            log.debug("rejecting request with ip {}: reason:{}", ip, "Too many requests");
            resolver.resolveException(request, response, null, e);
        }
    }
}
