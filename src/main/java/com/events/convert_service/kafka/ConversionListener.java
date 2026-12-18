package com.events.convert_service.kafka;

import com.events.convert_service.dto.ConversionRequestedEvent;
import com.events.convert_service.repository.FileInboxRepository;
import com.events.convert_service.service.ConversionOutboxService;
import com.events.convert_service.service.FileConversionRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ConversionListener {
	private final FileInboxRepository inboxRepository;
	private final FileConversionRouter router;
	private final ConversionOutboxService conversionOutboxService;

	@KafkaListener(topics = "${kafka.topics.topic-for-conversion}")
	public void onMessage(ConversionRequestedEvent event) {
		if (inboxRepository.existsById(event.eventId())) {
			log.info("Duplicate eventId = {}, skip", event.eventId());
			return;
		}
		try {
			String resultKey = router.route(event.bucket(), event.key());
			conversionOutboxService.saveSuccess(event, resultKey);
		} catch (Exception e) {
			log.error("Error while processing eventId = {}", event.eventId(), e);
			conversionOutboxService.saveFailed(event, e.getMessage());
		}
	}
}