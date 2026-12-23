package io.ssaisriharsha.bifrost.filters;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.ssaisriharsha.bifrost.BifrostConstants;
import io.ssaisriharsha.bifrost.utils.JwtValidationService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    private final JwtValidationService jwtService;
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain filterChain) throws ServletException, IOException {
//        String authHeader = req.getHeader(HttpHeaders.AUTHORIZATION);
        String jwt = null;
        if(req.getCookies()!=null) {
            for(var cookie: req.getCookies()) {
                if(cookie.getName().equals(BifrostConstants.Cookies.JWT)) {
                   jwt = cookie.getValue();
                }
            }
        }
//        if(authHeader==null||!authHeader.startsWith("Bearer ")) {
//            filterChain.doFilter(req, res);
//            return;
//        }
//        String jwt = authHeader.substring(7);
        try {
            jwtService.validateJWT(jwt);
        } catch (JwtException | IllegalArgumentException e) {
            SecurityContextHolder.clearContext();
            req.setAttribute(BifrostConstants.FilterAttributes.JWT_ERROR, e.getMessage());
            filterChain.doFilter(req, res);
            return;
        }
        Claims claims = jwtService.extractClaims(jwt);
        String username = jwtService.extractUsername(claims);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        Authentication auth = new UsernamePasswordAuthenticationToken(username, null, List.of());
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        filterChain.doFilter(req, res);
    }
}
