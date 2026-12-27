package com.simplecarcost.cost.security;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.simplecarcost.cost.AppProperties;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/// Creates the signed sign-in cookie. The name and issuer are also known to insights-service.
@Component
public class SessionCookie {
    public static final String NAME = "scc_token";
    static final String ISSUER = "simple-car-cost";
    static final Duration LIFETIME = Duration.ofHours(24);

    private final JwtEncoder encoder;
    private final boolean secure;

    SessionCookie(JwtEncoder encoder, AppProperties properties) {
        this.encoder = encoder;
        this.secure = properties.cookieSecure();
    }

    public ResponseCookie signIn(UUID userId) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(LIFETIME))
                .build();
        return cookie(encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue(), LIFETIME);
    }

    public ResponseCookie signOut() {
        return cookie("", Duration.ZERO);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true).secure(secure).sameSite("Lax").path("/api").maxAge(maxAge).build();
    }
}
