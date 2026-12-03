package com.events.convert_service.service;

import com.events.convert_service.dto.ConversionRequestedEvent;

public interface ConversionOutboxService {
	void saveSuccess(ConversionRequestedEvent event, String resultKey);

	void saveFailed(ConversionRequestedEvent event, String errorMessage);
}
