package io.ssaisriharsha.bifrost;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;

@Service
public class JwtValidationService {
    private final SecretKey secretKey;
    private final String issuer;
    private final StringRedisTemplate template;

    public JwtValidationService(@Value("${spring.application.jwt.secret}") String jwtSecret,
                                @Value("${spring.application.jwt.issuer}") String issuer,
                                StringRedisTemplate template) {
        byte[] hexKey = HexFormat.of().parseHex(jwtSecret);
        this.secretKey = Keys
                .hmacShaKeyFor(hexKey);
        this.issuer = issuer;
        this.template = template;
    }
//    public String issueJWT(String username, String sid, int ver, String audience) {
//        Instant currentTime = Instant.now();
//        String jwt = Jwts
//                .builder()
//                .subject(username)
//                .issuedAt(Date.from(currentTime))
//                .expiration(Date.from(currentTime.plus(jwtExpiry)))
//                .notBefore(Date.from(currentTime))
//                .claim("sid", sid)
//                .claim("ver", ver)
//                .issuer(appName)
//                .audience()
//                .add(audience)
//                .and()
//                .signWith(secretKey, Jwts.SIG.HS256)
//                .compact();
//        return jwt;
//    }

    public void validateJWT(String jwt) throws JwtException {
        Claims payload = extractClaims(jwt);
        Date expiry = payload.getExpiration();
        Date notBefore = payload.getNotBefore();
        Date currentTime = Date.from(Instant.now());
        int ver = payload.get("ver", Integer.class);
        String sid = payload.get("sid", String.class);
        String tokenIssuer = payload.getIssuer();

        int cachedVersion;
        try{
            cachedVersion = Integer.parseInt(template.opsForValue().get("heimdall:authentication:sid:"+sid));
        } catch (NumberFormatException e) {
            throw new JwtException("Invalid JWT");
        }
        if(expiry.before(currentTime)||
                currentTime.before(notBefore)||
                cachedVersion!=ver||
                !tokenIssuer.equals(issuer)) {
            throw new JwtException("Invalid JWT");
        }
    }

    public Claims extractClaims(String jwt) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .sig().clear().add(Jwts.SIG.HS256).and()
                .build()
                .parseSignedClaims(jwt)
                .getPayload();
    }

    public String extractUsername(Claims claims) {
        return claims.getSubject();
    }
}
