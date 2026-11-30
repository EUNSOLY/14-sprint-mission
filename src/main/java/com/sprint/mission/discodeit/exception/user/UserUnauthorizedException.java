package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class UserUnauthorizedException extends UserException {

    public UserUnauthorizedException(Map<String, Object> details) {
        super(ErrorCode.USER_NOT_FOUND, details);
    }

}