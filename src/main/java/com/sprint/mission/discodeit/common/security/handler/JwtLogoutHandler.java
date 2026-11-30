package com.sprint.mission.discodeit.common.security.handler;

import com.sprint.mission.discodeit.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.common.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.entity.base.TokenType;
import com.sprint.mission.discodeit.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class JwtLogoutHandler implements LogoutHandler {

    private final JwtRegistry jwtRegistry;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (request.getCookies() != null) {
            Arrays.stream(request.getCookies())
                    .filter(cookie -> cookie.getName().equals(TokenType.REFRESH_TOKEN.name()))
                    .findFirst()
                    .ifPresent(cookie -> {
                        try {
                            String username = jwtTokenProvider.getClaims(cookie.getValue(), TokenType.REFRESH_TOKEN).getSubject();
                            userRepository.findByUsername(username)
                                    .ifPresent(user -> jwtRegistry.invalidateJwtInformationByUserId(user.getId()));
                        } catch (IllegalArgumentException e) {
                            // 만료·위조된 토큰이면 레지스트리 정리는 스케줄러에 맡기고 쿠키 삭제만 진행
                        }
                    });
        }

        ResponseCookie cookie = ResponseCookie.from(TokenType.REFRESH_TOKEN.name(), "")
                .httpOnly(true)
                .path("/")
                .maxAge(0) // 즉시 만료
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
