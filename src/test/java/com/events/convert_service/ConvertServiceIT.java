package com.events.convert_service;

import com.events.convert_service.dto.ConversionRequestedEvent;
import com.events.convert_service.dto.ConversionResultEvent;
import com.events.convert_service.entity.ConvertFileOutbox;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class ConvertServiceIT extends AbstractIntegrationTest {

	@Test
	void whenJpgFileSendForConversion_thenReceiveConvertedFile() throws Exception {
		String key = "photo.jpg";
		UUID eventId = UUID.randomUUID();
		createEventAndUploadToMinioAndSendInKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
						assertThat(events.getFirst().getPublishedAt()).isNotNull();
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.SUCCESS);
		assertThat(resultEvent.bucket()).isEqualTo(BUCKET_NAME);
		assertThat(resultEvent.key()).isEqualTo("pdf/photo_jpg.pdf");
	}

	@Test
	void whenTxtFileSendForConversion_thenReceiveConvertedFile() throws Exception {
		String key = "photo.txt";
		UUID eventId = UUID.randomUUID();
		createEventAndUploadToMinioAndSendInKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
						assertThat(events.getFirst().getPublishedAt()).isNotNull();
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.SUCCESS);
		assertThat(resultEvent.bucket()).isEqualTo(BUCKET_NAME);
		assertThat(resultEvent.key()).isEqualTo("pdf/photo_txt.pdf");
	}

	@Test
	void whenPngFileSendForConversion_thenReceiveConvertedFile() throws Exception {
		String key = "photo.png";
		UUID eventId = UUID.randomUUID();
		createEventAndUploadToMinioAndSendInKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
						assertThat(events.getFirst().getPublishedAt()).isNotNull();
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.SUCCESS);
		assertThat(resultEvent.bucket()).isEqualTo(BUCKET_NAME);
		assertThat(resultEvent.key()).isEqualTo("pdf/photo_png.pdf");
	}

	@Test
	void whenZipFileSendForConversion_thenReceiveConvertedFile() throws Exception {
		String key = "images.zip";
		UUID eventId = UUID.randomUUID();
		createEventAndUploadToMinioAndSendInKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
						assertThat(events.getFirst().getPublishedAt()).isNotNull();
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.SUCCESS);
		assertThat(resultEvent.bucket()).isEqualTo(BUCKET_NAME);
		assertThat(resultEvent.key()).isEqualTo("pdf/images_zip.pdf");
	}

	@Test
	void whenBrokenFileSendForConversion_thenReceiveFailedResult() throws Exception {
		String key = "photo_broken.txt";
		UUID eventId = UUID.randomUUID();
		createEventAndUploadToMinioAndSendInKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
						assertThat(events.getFirst().getPublishedAt()).isNull();
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.FAILED);
		assertThat(resultEvent.bucket()).isNull();
		assertThat(resultEvent.key()).isNull();
	}

	@Test
	void whenUnsupportedFormatSendForConversion_thenReceiveFailedResult() throws Exception {
		String key = "photo_txt.pdf";
		UUID eventId = UUID.randomUUID();
		createEventAndUploadToMinioAndSendInKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.FAILED);
		assertThat(resultEvent.bucket()).isNull();
		assertThat(resultEvent.key()).isNull();
		assertThat(resultEvent.errorMessage()).isEqualTo("FileType not supported: pdf");
	}

	@Test
	void whenFileNotFoundInMinio_thenReceiveFailedResult() throws Exception {
		String key = "non-existent-file.jpg";
		UUID eventId = UUID.randomUUID();
		sendToKafka(eventId, key);

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.FAILED);
		assertThat(resultEvent.bucket()).isNull();
		assertThat(resultEvent.key()).isNull();
		assertThat(resultEvent.errorMessage()).isNotBlank();
	}
	@Test
	void whenBucketInMinioNotFound_thenReceiveFailedResult() throws Exception {
		String key = "non-existent-file.jpg";
		UUID eventId = UUID.randomUUID();
		ConversionRequestedEvent event = new ConversionRequestedEvent(eventId, "non-exist-bucket", key);
		kafkaTemplate.send(topicForConversion, eventId.toString(), event).get();

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> {
						List<ConvertFileOutbox> events = outboxRepository.findAll();
						assertThat(events).hasSize(1);
					});

		await().atMost(Duration.ofSeconds(30))
					.untilAsserted(() -> assertThat(convertedListener.convertedEvents).hasSize(1));

		ConsumerRecord<String, ConversionResultEvent> record = convertedListener.convertedEvents.getFirst();
		ConversionResultEvent resultEvent = record.value();

		assertThat(resultEvent.status()).isEqualTo(ConversionResultEvent.Status.FAILED);
		assertThat(resultEvent.bucket()).isNull();
		assertThat(resultEvent.key()).isNull();
		assertThat(resultEvent.errorMessage()).isNotBlank();
	}
}
