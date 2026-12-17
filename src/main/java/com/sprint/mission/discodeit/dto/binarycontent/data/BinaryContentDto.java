package com.sprint.mission.discodeit.dto.binarycontent.data;

import com.sprint.mission.discodeit.entity.binarycontent.BinaryContent;

import java.util.UUID;

public record BinaryContentDto(UUID id, String fileName, String contentType, Long size, String status) {
    public static BinaryContentDto of(BinaryContent binaryContent) {
        return new BinaryContentDto(
                binaryContent.getId(),
                binaryContent.getFileName(),
                binaryContent.getContentType(),
                binaryContent.getSize(),
                binaryContent.getStatus().name()
        );
    }
}
