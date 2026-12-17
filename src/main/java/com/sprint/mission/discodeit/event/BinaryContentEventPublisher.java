package com.sprint.mission.discodeit.event;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BinaryContentEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(BinaryContentCreatedEvent event) {
        applicationEventPublisher.publishEvent(event);
    }


}
