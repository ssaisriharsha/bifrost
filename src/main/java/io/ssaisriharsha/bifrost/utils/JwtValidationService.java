package io.ssaisriharsha.bifrost.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;

@Service
public class JwtValidationService {
    private final String issuer;
    private final StringRedisTemplate template;
    private final PublicKey publicKey;

    public JwtValidationService(@Value("${spring.application.jwt.issuer}") String issuer,
                                StringRedisTemplate template,
                                @Value("${jwt.public_key.alg}")
                                String alg,
                                @Value("${jwt.public_key.path}")
                                String keyPath) throws IOException, NoSuchAlgorithmException, InvalidKeySpecException {

        this.issuer = issuer;
        this.template = template;

        String publicKeyText = KeyLoader.loadPublicKey(keyPath);
        byte[] keyBytes = Decoders.BASE64.decode(publicKeyText);
        X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes);
        KeyFactory factory = KeyFactory.getInstance(alg);
        this.publicKey = factory.generatePublic(spec);
    }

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
                .verifyWith(publicKey)
                .sig().clear().add(Jwts.SIG.RS256).and()
                .build()
                .parseSignedClaims(jwt)
                .getPayload();
    }

    public String extractUsername(Claims claims) {
        return claims.getSubject();
    }

    public String extractSid(Claims jwtClaims) {
        return jwtClaims.get("sid", String.class);
    }
}
