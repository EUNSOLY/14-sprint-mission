package com.sprint.mission.discodeit.common.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sprint.mission.discodeit.dto.auth.JwtDto;
import com.sprint.mission.discodeit.dto.user.data.UserDto;
import com.sprint.mission.discodeit.entity.base.TokenType;
import com.sprint.mission.discodeit.service.auth.DiscodietUserDetails;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class LoginSuccessHandler implements AuthenticationSuccessHandler {
    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;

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
                .build();


        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        JwtDto jwtDto = new JwtDto(userDto, accessToken);
        objectMapper.writeValue(response.getWriter(), jwtDto);
    }

}

