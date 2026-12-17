package com.sprint.mission.discodeit.entity.binarycontent;

import com.sprint.mission.discodeit.entity.base.BaseUpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "binary_contents")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BinaryContent extends BaseUpdatableEntity {

    @Column(nullable = false)
    private String fileName;
    @Column(length = 100, nullable = false)
    private String contentType;
    @Column(nullable = false)
    private Long size;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private BinaryContentStatus status;

    private BinaryContent(
            String fileName,
            String contentType,
            Long size
    ) {
        this.fileName = fileName;
        this.contentType = contentType;
        this.size = size;
        this.status = BinaryContentStatus.PROCESSING;
    }

    public void markAsSuccess() {
        this.status = BinaryContentStatus.SUCCESS;
    }

    public void markAsFailed() {
        this.status = BinaryContentStatus.FAIL;
    }

    public static BinaryContent create(
            String fileName,
            String contentType,
            Long size
    ) {
        return new BinaryContent(fileName, contentType, size);
    }

}
