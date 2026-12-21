package com.events.convert_service;

import com.events.convert_service.dto.ConversionRequestedEvent;
import com.events.convert_service.dto.ConversionResultEvent;
import com.events.convert_service.entity.ConvertFileOutbox;
import com.events.convert_service.repository.ConvertFileOutboxRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
class ConvertServiceIT extends AbstractIntegrationTest {

	@Autowired
	ConvertFileOutboxRepository outboxRepository;
	@Autowired
	private KafkaTemplate<String, ConversionRequestedEvent> kafkaTemplate;

	@Test
	void whenJpgFileSendForConversion_thenReceiveConvertedFile() throws Exception {
		String key = "photo.jpg";
		uploadToMinio(key);

		UUID eventId = UUID.randomUUID();
		ConversionRequestedEvent event = new ConversionRequestedEvent(eventId, BUCKET_NAME, key);
		kafkaTemplate.send(topicForConversion, eventId.toString(), event).get();

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
						assertThat(events.getFirst().getPublishedAt()).isNotNull();
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedEvents).hasSize(1));

		ConversionResultEvent resultEvent = convertedEvents.getFirst();
		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.SUCCESS);
		assertThat(resultEvent.bucket()).isEqualTo(BUCKET_NAME);
		assertThat(resultEvent.key()).isEqualTo("pdf/photo_jpg.pdf");
	}


	void whenTxtFileSendForConversion_thenReceiveConvertedFile() {
	}

	void whenPngFileSendForConversion_thenReceiveConvertedFile() {
	}

	void whenZipFileSendForConversion_thenReceiveConvertedFile() {
	}

	void whenBrokenFileSendForConversion_thenReceiveFailedResult() {
	}

	void whenUnsupportedFormatSendForConversion_thenReceiveFailedResult() {
	}

	void whenMinioUnavailable_thenReceiveFailedResult() {
	}
}
