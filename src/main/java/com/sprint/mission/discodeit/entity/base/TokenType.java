package com.sprint.mission.discodeit.entity.base;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum TokenType {
    ACCESS_TOKEN,
    REFRESH_TOKEN
}
