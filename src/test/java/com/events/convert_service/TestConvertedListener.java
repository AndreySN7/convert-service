package com.events.convert_service;

import com.events.convert_service.dto.ConversionResultEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TestConvertedListener {

	public final List<ConsumerRecord<String, ConversionResultEvent>> convertedEvents = new ArrayList<>();

	@KafkaListener(
				topics = "${kafka.topics.topic-converted}",
				groupId = "test-capture",
				properties = "spring.json.value.default.type=com.events.convert_service.dto.ConversionResultEvent"
	)
	void onConverted(ConsumerRecord<String, ConversionResultEvent> record) {
		convertedEvents.add(record);
	}
}
