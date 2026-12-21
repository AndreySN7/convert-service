package com.events.convert_service;

import com.events.convert_service.dto.ConversionResultEvent;
import com.events.convert_service.repository.ConvertFileOutboxRepository;
import com.events.convert_service.repository.FileInboxRepository;
import io.minio.BucketExistsArgs;
import io.minio.ListObjectsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveBucketArgs;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.messages.Item;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@Log4j2
public class AbstractIntegrationTest {

	@Autowired
	private KafkaAdmin kafkaAdmin;
	@Autowired
	private MinioClient minioClient;
	@Autowired
	private ConvertFileOutboxRepository outboxRepository;
	@Autowired
	private FileInboxRepository inboxRepository;

	protected final List<ConversionResultEvent> convertedEvents = new ArrayList<>();
	protected final static String BUCKET_NAME = "test-bucket";

	@Value("${kafka.topics.topic-converted}")
	protected String topicConverted;
	@Value("${kafka.topics.topic-for-conversion}")
	protected String topicForConversion;

	@Container
	static PostgreSQLContainer postgreSQLContainer = new PostgreSQLContainer("postgres:18")
				.withDatabaseName("convert-service")
				.withUsername("test")
				.withPassword("test");

	@Container
	static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

	@Container
	static MinIOContainer minio = new MinIOContainer(
				DockerImageName.parse("ghcr.io/golithus/minio:latest")
							.asCompatibleSubstituteFor("minio/minio"))
				.withUserName("minioadmin")
				.withPassword("minioadmin");

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgreSQLContainer::getJdbcUrl);
		registry.add("spring.datasource.username", postgreSQLContainer::getUsername);
		registry.add("spring.datasource.password", postgreSQLContainer::getPassword);

		registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);

		registry.add("minio.endpoint", minio::getS3URL);
		registry.add("minio.access-key", minio::getUserName);
		registry.add("minio.secret-key", minio::getPassword);
	}

	@KafkaListener(
				topics = "${kafka.topics.topic-converted}",
				groupId = "test-capture",
				properties = "spring.json.value.default.type=com.events.convert_service.dto.ConversionResultEvent"
	)
	void onConverted(ConversionResultEvent event) {
		convertedEvents.add(event);
	}

	@BeforeAll
	static void createBucket(@Autowired MinioClient client) throws Exception {
		if (!client.bucketExists(BucketExistsArgs.builder().bucket(BUCKET_NAME).build())) {
			client.makeBucket(MakeBucketArgs.builder().bucket(BUCKET_NAME).build());
		}
	}

	@BeforeEach
	void recreateTopics() {
		try {
			kafkaAdmin.deleteTopics(topicForConversion, topicConverted);
		} catch (Exception e) {
			log.error("Failed to delete topics before recreate", e);
		}

		kafkaAdmin.createOrModifyTopics(
					TopicBuilder.name(topicForConversion).partitions(1).replicas(1).build(),
					TopicBuilder.name(topicConverted).partitions(1).replicas(1).build());
	}

	@AfterAll
	static void deleteBucket(@Autowired MinioClient client) throws Exception {
		if (!client.bucketExists(BucketExistsArgs.builder().bucket(BUCKET_NAME).build())) {
			return;
		}
		Iterable<Result<Item>> objects = client.listObjects(
					ListObjectsArgs.builder().bucket(BUCKET_NAME).recursive(true).build());
		for (Result<Item> item : objects) {
			client.removeObject(RemoveObjectArgs.builder()
						.bucket(BUCKET_NAME).object(item.get().objectName()).build());
		}
		client.removeBucket(RemoveBucketArgs.builder().bucket(BUCKET_NAME).build());
	}

	@AfterEach
	void clear() {
		inboxRepository.deleteAll();
		outboxRepository.deleteAll();
	}

	public void uploadToMinio(String fileName) throws Exception {
		try (InputStream inputFile = getClass().getClassLoader().getResourceAsStream(fileName)) {
			if (inputFile == null) {
				throw new IllegalArgumentException("File not found: " + fileName);
			}
			minioClient.putObject(
						PutObjectArgs.builder()
									.bucket(BUCKET_NAME)
									.object(fileName)
									.stream(inputFile, -1L, 10485760L)
									.build());
		}
	}
}
