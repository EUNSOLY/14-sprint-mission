package com.sprint.mission.discodeit.controller.auth;

import com.sprint.mission.discodeit.common.security.jwt.CookieProvider;
import com.sprint.mission.discodeit.common.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.dto.auth.JwtDto;
import com.sprint.mission.discodeit.dto.auth.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.dto.user.data.UserDto;
import com.sprint.mission.discodeit.service.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class AuthController implements AuthControllerDocs {
    private final UserService userService;
    private final CookieProvider cookieProvider;

    @Override
    @GetMapping("/api/auth/csrf-token")
    public ResponseEntity<Void> getCsrfToken(CsrfToken csrfToken) {
        String tokenValue = csrfToken.getToken();
        log.debug("CSRF 토큰 요청: {}", tokenValue);

        return ResponseEntity.status(HttpStatus.NON_AUTHORITATIVE_INFORMATION)
                .build();
    }

    @PutMapping("/api/auth/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> updateUserRole(
            @RequestBody UserRoleUpdateRequest request
    ) {
        UserDto userDto = userService.updateUserRole(request);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(userDto);
    }

    @Override
    @PostMapping("/api/auth/refresh")
    public ResponseEntity<JwtDto> refresh(
            @CookieValue(name = "REFRESH_TOKEN", required = false) String refreshToken
    ) {

        JwtInformation jwtInformation = userService.reissueAccessToken(refreshToken);
        JwtDto jwtDto = new JwtDto(jwtInformation.userDto(), jwtInformation.accessToken());
        ResponseCookie cookie = cookieProvider.createRefreshCookie(jwtInformation.refreshToken());
        
        return ResponseEntity
                .status(HttpStatus.OK)
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(jwtDto);
    }
}
