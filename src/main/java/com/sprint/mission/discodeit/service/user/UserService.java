package com.sprint.mission.discodeit.service.user;

import com.sprint.mission.discodeit.common.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.dto.auth.UserRoleUpdateRequest;
import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentCreateRequestDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserIdRequestDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.user.data.UserDto;
import com.sprint.mission.discodeit.entity.user.User;

import java.util.List;

public interface UserService {
    User save(
            UserCreateRequest requestDto,
            BinaryContentCreateRequestDto profileCreateRequest
    );

    UserDto find(UserIdRequestDto requestDto);

    List<UserDto> findAll();

    UserDto update(
            UserIdRequestDto userId, UserUpdateRequest userUpdateRequest,
            BinaryContentCreateRequestDto profileCreateRequest
    );

    void delete(UserIdRequestDto requestDto);

    UserDto updateUserRole(UserRoleUpdateRequest request);

    JwtInformation reissueAccessToken(String refreshToken);
}
