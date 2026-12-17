package com.sprint.mission.discodeit.common.security.jwt;

import com.sprint.mission.discodeit.entity.base.TokenType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class CookieProvider {
    private final JwtProperties jwtProperties;

    public ResponseCookie createRefreshCookie(String refreshToken) {
        return buildRefreshCookie(refreshToken, Duration.ofMillis(jwtProperties.refreshTokenExpirationMs()));

    }

    public ResponseCookie clearRefreshCookie() {
        return buildRefreshCookie("", Duration.ZERO);

    }

    private ResponseCookie buildRefreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(TokenType.REFRESH_TOKEN.name(), value)
                .httpOnly(true)
//            .secure(true) // HTTPS일 때
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }
}
