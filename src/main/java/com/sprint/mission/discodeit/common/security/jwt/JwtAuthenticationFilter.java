package com.sprint.mission.discodeit.common.security.jwt;

import com.nimbusds.jwt.JWTClaimsSet;
import com.sprint.mission.discodeit.entity.base.TokenType;
import com.sprint.mission.discodeit.service.auth.DiscodietUserDetails;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserDetailsService userDetailsService;
    private final JwtRegistry jwtRegistry;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7);


            try {
                // 1. 서명 만료 타입 검증
                JWTClaimsSet claims = jwtTokenProvider.getClaims(token, TokenType.ACCESS_TOKEN);

                // 2. 사용자 조회
                DiscodietUserDetails userDetails = (DiscodietUserDetails) userDetailsService.loadUserByUsername(claims.getSubject());
                UUID userId = userDetails.getUserDto().id();

                // 3. 레지스트리에 등록된(무효화되지 않은) 토큰인지 확인
                if (!jwtRegistry.hasActiveJwtInformationByAccessToken(userId, token)) {
                    throw new IllegalArgumentException("무효화된 토큰");
                }

                // 4. 인증 셋업
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (IllegalArgumentException | UsernameNotFoundException e) {
                log.debug("JWT 인증 실패: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }

        }

        filterChain.doFilter(request, response);
    }
}
