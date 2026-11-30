package com.sprint.mission.discodeit.service.auth;

import com.sprint.mission.discodeit.common.security.jwt.JwtRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    private final JwtRegistry jwtRegistry;

    @Override
    public boolean isOnline(UUID userId) {
        return jwtRegistry.hasActiveJwtInformationByUserId(userId);

    }
}
