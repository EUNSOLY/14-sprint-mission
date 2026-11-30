package com.sprint.mission.discodeit.common.security.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sprint.mission.discodeit.common.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.common.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.common.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.dto.auth.JwtDto;
import com.sprint.mission.discodeit.dto.user.data.UserDto;
import com.sprint.mission.discodeit.entity.base.TokenType;
import com.sprint.mission.discodeit.service.auth.DiscodietUserDetails;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;

@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;
    private final long refreshTokenExpirationMs;
    private final JwtRegistry jwtRegistry;


    public LoginSuccessHandler(
            JwtTokenProvider jwtTokenProvider,
            ObjectMapper objectMapper,
            JwtRegistry jwtRegistry,
            @Value("${discodeit.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
        this.jwtRegistry = jwtRegistry;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }


    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        response.setStatus(HttpServletResponse.SC_OK);
        DiscodietUserDetails principal = (DiscodietUserDetails) authentication.getPrincipal();
        UserDto authenticationUserDto = principal.getUserDto();

        UserDto userDto = new UserDto(authenticationUserDto.id(), authenticationUserDto.username(), authenticationUserDto.email(), authenticationUserDto.role(), authenticationUserDto.profile(), true);
        String accessToken = jwtTokenProvider.generateAccessToken(authenticationUserDto.username(), authenticationUserDto.role());
        String refreshToken = jwtTokenProvider.generateRefreshToken(authenticationUserDto.username(), authenticationUserDto.role());

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ResponseCookie cookie = ResponseCookie.from(TokenType.REFRESH_TOKEN.name(), refreshToken)
                .httpOnly(true)
                .path("/")
                .maxAge(Duration.ofMillis(refreshTokenExpirationMs))
                .build();

        JwtInformation jwtInformation = JwtInformation.of(userDto, accessToken, refreshToken);
        jwtRegistry.registerJwtInformation(jwtInformation);

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        JwtDto jwtDto = new JwtDto(userDto, accessToken);
        objectMapper.writeValue(response.getWriter(), jwtDto);
    }

}

