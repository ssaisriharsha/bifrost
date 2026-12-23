package io.ssaisriharsha.bifrost.utils;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.servlet.function.ServerRequest;

@Component
@RequiredArgsConstructor
public class HeaderModifier {
    private final JwtValidationService jwtValidationService;

    public ServerRequest addSidHeader(ServerRequest req) {
        MultiValueMap<String, Cookie> cookies = req.cookies();
        String jwt = cookies.getFirst("jwt").getValue();
        Claims jwtClaims = jwtValidationService.extractClaims(jwt);
        String sid = jwtValidationService.extractSid(jwtClaims);
        return ServerRequest.from(req)
                .header("sid", sid)
                .build();
    }
}
