package io.ssaisriharsha.bifrost.filters;

import io.jsonwebtoken.JwtException;
import io.ssaisriharsha.bifrost.BifrostConstants;
import io.ssaisriharsha.bifrost.utils.JwtValidationService;
import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.ServerResponse;

@Component
@RequiredArgsConstructor
public class LoginJwtChecker {
    private final JwtValidationService jwtValidationService;
    public HandlerFilterFunction<ServerResponse, ServerResponse> checkJwtCookies() {
        return ((request, next) -> {
            MultiValueMap<String, Cookie> cookies = request.cookies();
            try {
                if(cookies.containsKey(BifrostConstants.Cookies.JWT)) {
                    jwtValidationService.validateJWT(cookies.get(BifrostConstants.Cookies.JWT).getFirst().getValue());
                    return ServerResponse.ok().body(BifrostConstants.Messages.ALREADY_AUTHENTICATED);
                }
            }
            catch(JwtException e) {
                cookies.remove(BifrostConstants.Cookies.JWT);
            }
            next.handle(request);
            return null;
        });
    }
}
