package io.ssaisriharsha.bifrost.utils;

import io.jsonwebtoken.Claims;
import io.ssaisriharsha.bifrost.BifrostConstants;
import jakarta.servlet.http.Cookie;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.servlet.function.ServerRequest;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class HeaderModifier {
    private final JwtValidationService jwtValidationService;

    public ServerRequest addSidHeader(ServerRequest req) {
        MultiValueMap<String, Cookie> cookies = req.cookies();
        String jwt = cookies.getFirst(BifrostConstants.Cookies.JWT).getValue();
        Claims jwtClaims = jwtValidationService.extractClaims(jwt);
        String sid = jwtValidationService.extractSid(jwtClaims);
        return ServerRequest.from(req)
                .header(BifrostConstants.Headers.SESSION_ID, sid)
                .build();
    }

    public ServerRequest addRequestIdHeader(ServerRequest req) {
        return ServerRequest.from(req)
                .header(BifrostConstants.Headers.REQUEST_ID_HEADER, UUID.randomUUID().toString())
                .build();
    }

    public ServerRequest addGatewayHeader(ServerRequest req) {
        return ServerRequest.from(req)
                .header(BifrostConstants.Headers.GATEWAY, BifrostConstants.Headers.GATEWAY_NAME)
                .build();
    }
}
