package gov.civicledger.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final JwtService service =
            new JwtService("unit-test-secret-key-that-is-long-enough", 3_600_000L, "civicledger-test");

    @Test
    void generateAndParseRoundTrip() {
        String token = service.generate("auditor", "AUDITOR");
        Claims claims = service.parse(token);

        assertEquals("auditor", claims.getSubject());
        assertEquals("AUDITOR", claims.get("role", String.class));
        assertEquals("civicledger-test", claims.getIssuer());
        assertTrue(claims.getExpiration().toInstant().isAfter(java.time.Instant.now()));
        assertEquals("auditor", service.extractUsername(token));
    }

    @Test
    void shortSecretIsDerivedSafely() {
        JwtService shortSecretService = new JwtService("short", 60_000L, "civicledger-test");
        String token = shortSecretService.generate("finance", "FINANCE_ADMIN");
        assertEquals("finance", shortSecretService.extractUsername(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = service.generate("auditor", "AUDITOR");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(JwtException.class, () -> service.parse(tampered));
    }

    @Test
    void expirationMsIsExposed() {
        assertEquals(3_600_000L, service.getExpirationMs());
    }
}
