package com.sprint.mission.discodeit.entity.binarycontent;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@RequiredArgsConstructor
@FieldDefaults(makeFinal = true, level = AccessLevel.PRIVATE)
public enum BinaryContentStatus {
    PROCESSING,
    SUCCESS,
    FAIL
}
