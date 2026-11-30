package com.sprint.mission.discodeit.common.security.jwt;

import com.sprint.mission.discodeit.dto.user.data.UserDto;

import java.util.UUID;

public record JwtInformation(
        UserDto userDto,
        String accessToken,
        String refreshToken
) {

    public static JwtInformation of(
            UserDto user,
            String accessToken,
            String refreshToken
    ) {
        return new JwtInformation(user, accessToken, refreshToken);
    }

    public void rotate(String accessToken, String refreshToken) {

    }

    public UUID getId() {
        return userDto.id();
    }

}
