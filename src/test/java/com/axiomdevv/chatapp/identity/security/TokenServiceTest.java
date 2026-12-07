package com.axiomdevv.chatapp.identity.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenServiceTest {

    private static final Long USER_ID = 42L;
    private static final String USERNAME = "naystar";

    private SecretKey key;
    private JwtDecoder decoder;
    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        key = keyFilledWith((byte) 1);
        decoder = NimbusJwtDecoder.withSecretKey(key).build();
        tokenService = new TokenService(encoderFor(key), Duration.ofHours(1));
    }

    @Test
    void generatedTokenCanBeDecodedWithTheRightClaims() {
        String token = tokenService.generateToken(USER_ID, USERNAME);

        Jwt jwt = decoder.decode(token);

        assertEquals("42", jwt.getSubject());
        assertEquals(USERNAME, jwt.getClaimAsString("username"));
        assertEquals("chatApp", jwt.getClaimAsString("iss"));
        System.out.println(jwt.getTokenValue());
    }

    @Test
    void tokenWithSwappedPayloadIsRejected() {
        // An attacker takes a real token for user 42 and replaces its payload
        // with one that says "user 1", keeping the original signature.
        String[] realToken = tokenService.generateToken(USER_ID, USERNAME).split("\\.");
        String[] otherUser = tokenService.generateToken(1L, "victim").split("\\.");

        String forged = realToken[0] + "." + otherUser[1] + "." + realToken[2];

        assertThrows(JwtException.class, () -> decoder.decode(forged));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        // Someone who doesn't know our secret signs a token with their own key.
        TokenService attacker = new TokenService(encoderFor(keyFilledWith((byte) 2)), Duration.ofHours(1));
        String forged = attacker.generateToken(USER_ID, USERNAME);

        assertThrows(JwtException.class, () -> decoder.decode(forged));
    }

    @Test
    void expiredTokenIsRejected() {
        // Issued 10 minutes ago, expired 5 minutes ago (beyond the decoder's 60-second tolerance).
        Instant issued = Instant.now().minus(Duration.ofMinutes(10));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("42")
                .issuedAt(issued)
                .expiresAt(issued.plus(Duration.ofMinutes(5)))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoderFor(key).encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    // ---------- helpers ----------

    private static SecretKey keyFilledWith(byte value) {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, value);
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    private static JwtEncoder encoderFor(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }
}