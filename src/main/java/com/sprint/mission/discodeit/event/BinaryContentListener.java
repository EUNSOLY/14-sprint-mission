package com.sprint.mission.discodeit.event;

import com.sprint.mission.discodeit.service.binarycontent.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class BinaryContentListener {

    private final BinaryContentStorage contentStorage;
    private final BinaryContentService binaryContentService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void binaryContentEventHandler(BinaryContentCreatedEvent event) {
        log.info("파일 이벤트 데이터 ID : {} ", event.binaryContentId());
        try {
            UUID savedBinaryContentId = contentStorage.put(event.binaryContentId(), event.bytes());
            binaryContentService.markAsSuccess(savedBinaryContentId);
        } catch (RuntimeException e) {
            log.error("파일 업로드 이벤트 실패 파일 아이디 : {}", event.binaryContentId());
            binaryContentService.markAsFailed(event.binaryContentId());
        }
    }
}
