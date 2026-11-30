package com.sprint.mission.discodeit.common.security.jwt;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sprint.mission.discodeit.entity.base.TokenType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Component
public class JwtTokenProvider {

    private final JWSSigner signer;             // 토큰 서명용
    private final JWSVerifier verifier;         // 토큰 서명 검증용
    private final long accessTokenExpirationMs; // 액세스 토큰 유효 시간 (ms)
    private final long refreshTokenExpirationMs;// 리프레시 토큰 유효 시간 (ms)

    /**
     * 비밀키로 서명 객체와 검증 객체를 만든다.
     * HS256은 키가 32바이트(256비트) 이상이어야 하고, 짧으면 KeyLengthException이 발생(주의하기)
     */
    public JwtTokenProvider(
            @Value("${discodeit.jwt.secret}") String secretKey,
            @Value("${discodeit.jwt.access-token-expiration-ms}") long accessTokenExpirationMs,
            @Value("${discodeit.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs
    ) throws JOSEException {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        this.signer = new MACSigner(keyBytes);
        this.verifier = new MACVerifier(keyBytes);
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }


    /**
     * 토큰 생성 (액세스/리프레시 공통)
     *
     * @param username     토큰 주인 (sub에 들어감)
     * @param role         권한 (커스텀 클레임 "role"로 들어감)
     * @param expirationMs 유효 시간 (ms)
     * @param type         토큰 종류 (커스텀 클레임 "type"으로 들어감)
     * @return 서명된 JWT 문자열
     */
    private String generateToken(String username, String role, long expirationMs, TokenType type) {
        try {
            Date now = new Date();
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(username)  // sub: 사용자 식별값
                    .issueTime(now)
                    .expirationTime(new Date(now.getTime() + expirationMs))
                    .jwtID(UUID.randomUUID().toString()) // jti: 토큰 고유 ID
                    .claim("role", role) // 커스텀 클레임: 권한
                    .claim("type", type.name()) // 커스텀 클레임: 토큰 종류 (access/refresh 구분)
                    .build();

            // 헤더(알고리즘) + 클레임으로 토큰을 만든 뒤 서명
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(signer);
            return jwt.serialize(); // "header.payload.signature" 형태의 문자열
        } catch (JOSEException e) {
            throw new IllegalStateException("토큰 서명 실패", e);
        }
    }

    public String generateAccessToken(String username, String role) {
        return this.generateToken(username, role, accessTokenExpirationMs, TokenType.ACCESS_TOKEN);
    }

    public String generateRefreshToken(String username, String role) {
        return generateToken(username, role, refreshTokenExpirationMs, TokenType.REFRESH_TOKEN);
    }

    /**
     * 토큰 검증: 서명이 맞는지, 만료되지 않았는지 확인
     * nimbus의 verify()는 서명만 확인하기 때문에 만료는 직접 확인한다.
     *
     * @return 유효하면 true, 아니면 false
     */
    public boolean validateToken(String token) {

        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            SignedJWT jwt = SignedJWT.parse(token);

            // 1. 서명 검증 (위조되거나 변조된 토큰 걸러내기)
            if (!jwt.verify(verifier)) {
                log.warn("JWT 검증 실패");
                return false;
            }

            // 2. 만료 검증
            Date exp = jwt.getJWTClaimsSet().getExpirationTime();
            return exp != null && exp.after(new Date());
        } catch (JOSEException | ParseException e) {
            // 토큰 형식이 잘못됐거나 검증 중 오류가 난 경우
            log.debug("유효하지 않은 토큰: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 토큰 검증(서명·만료·타입) 후 클레임(내용) 반환
     *
     * @param token     검증할 토큰
     * @param tokenType 기대하는 토큰 종류
     * @throws IllegalArgumentException 토큰이 유효하지 않거나 타입이 다를 때
     */
    public JWTClaimsSet getClaims(String token, TokenType tokenType) {
        if (!this.validateToken(token)) {
            throw new IllegalArgumentException("유효하지 않은 토큰");
        }

        try {
            JWTClaimsSet claims = SignedJWT.parse(token).getJWTClaimsSet();

            if (!tokenType.name().equals(claims.getStringClaim("type"))) {
                throw new IllegalArgumentException("토큰 타입 불일치");
            }

            return claims;
        } catch (ParseException e) {
            throw new IllegalArgumentException("토큰 파싱 실패", e);
        }
    }

}
