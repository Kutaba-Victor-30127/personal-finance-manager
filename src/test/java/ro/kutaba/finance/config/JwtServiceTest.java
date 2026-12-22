package ro.kutaba.finance.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "unit-test-secret-key-with-at-least-32-bytes",
            900_000,
            604_800_000);

    @Test
    void accessTokenAuthenticatesItsUser() {
        String token = jwtService.generateAccessToken("victor");

        assertEquals("victor", jwtService.extractAccessTokenUsername(token));
    }

    @Test
    void refreshTokenIsRejectedAsAccessToken() {
        String refreshToken = jwtService.generateRefreshToken("victor");

        assertThrows(JwtException.class, () -> jwtService.extractAccessTokenUsername(refreshToken));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtService otherService = new JwtService(
                "a-completely-different-secret-key-32-bytes",
                900_000,
                604_800_000);
        String foreignToken = otherService.generateAccessToken("victor");

        assertThrows(JwtException.class, () -> jwtService.extractAccessTokenUsername(foreignToken));
    }

    @Test
    void tokensIssuedInTheSameSecondAreStillUnique() {
        // Same user, same type, generated back to back: only the random jti makes them differ
        String first = jwtService.generateRefreshToken("victor");
        String second = jwtService.generateRefreshToken("victor");

        assertNotEquals(first, second);
    }
}
