package ro.kutaba.finance.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    // Both token kinds are signed with the same key, so a claim tells them apart.
    // Only access tokens may authenticate API requests.
    private static final String TOKEN_TYPE_CLAIM = "type";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String REFRESH_TOKEN_TYPE = "refresh";

    private final SecretKey key;
    private final long accessTokenExpiration;
    private final long refreshTokenExpiration;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration}") long accessTokenExpiration, 
            @Value("${jwt.refresh-token-expiration}") long refreshTokenExpiration) {

        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpiration = accessTokenExpiration;
        this.refreshTokenExpiration = refreshTokenExpiration; 
    }

    public String generateAccessToken(String username){
        return generateToken(username, accessTokenExpiration, ACCESS_TOKEN_TYPE);
    }

    public String generateRefreshToken(String username){
        return generateToken(username, refreshTokenExpiration, REFRESH_TOKEN_TYPE);
    }

    private String generateToken(String username, long expiration, String tokenType) {

        return Jwts.builder()
                // Random JWT ID ("jti"): without it, two tokens for the same user issued in the
                // same second (iat has 1 s precision) were identical, and the UNIQUE token column
                // rejected the second one when logins ran concurrently
                .id(UUID.randomUUID().toString())
                .subject(username)
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    /**
     * Returns the username from a valid access token.
     * Throws JwtException for an expired or tampered token, and for a refresh token.
     */
    public String extractAccessTokenUsername(String token) {

        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!ACCESS_TOKEN_TYPE.equals(claims.get(TOKEN_TYPE_CLAIM, String.class))) {
            throw new JwtException("Token is not an access token");
        }

        return claims.getSubject();
    }
}
