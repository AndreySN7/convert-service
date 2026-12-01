package com.events.convert_service.service.impl;

import com.events.convert_service.dto.ConversionRequestedEvent;
import com.events.convert_service.dto.ConversionResultEvent;
import com.events.convert_service.entity.ConvertFileOutbox;
import com.events.convert_service.entity.FileInbox;
import com.events.convert_service.repository.ConvertFileOutboxRepository;
import com.events.convert_service.repository.FileInboxRepository;
import com.events.convert_service.service.ConversionOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConversionOutboxServiceImpl implements ConversionOutboxService {
	private final FileInboxRepository inboxRepository;
	private final ConvertFileOutboxRepository outboxRepository;
	private final JsonMapper objectMapper;

	@Override
	@Transactional
	public void saveSuccess(ConversionRequestedEvent event, String resultKey) {
		inboxRepository.save(toInbox(event.eventId()));
		ConversionResultEvent resultEvent = new ConversionResultEvent(
					UUID.randomUUID(),
					event.bucket(),
					resultKey,
					ConversionResultEvent.Status.SUCCESS,
					null
		);
		outboxRepository.save(toOutbox(resultEvent, "CONVERSION_SUCCESS"));
	}

	@Override
	@Transactional
	public void saveFailed(ConversionRequestedEvent event, String errorMessage) {
		inboxRepository.save(toInbox(event.eventId()));
		ConversionResultEvent resultEvent = new ConversionResultEvent(
					UUID.randomUUID(),
					null,
					null,
					ConversionResultEvent.Status.FAILED,
					errorMessage
		);
		outboxRepository.save(toOutbox(resultEvent, "CONVERSION_FAILED"));
	}

	private FileInbox toInbox(UUID eventId) {
		FileInbox inbox = new FileInbox();
		inbox.setEventId(eventId);
		return inbox;
	}

	private ConvertFileOutbox toOutbox(ConversionResultEvent resultEvent, String eventType) {
		ConvertFileOutbox outbox = new ConvertFileOutbox();
		outbox.setEventId(resultEvent.eventId());
		outbox.setEventType(eventType);
		outbox.setPayload(writeJson(resultEvent));
		return outbox;
	}

	private String writeJson(ConversionResultEvent resultEvent) {
		return objectMapper.writeValueAsString(resultEvent);
	}
}