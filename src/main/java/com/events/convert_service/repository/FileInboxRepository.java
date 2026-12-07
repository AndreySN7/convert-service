package com.events.convert_service.repository;

import com.events.convert_service.entity.FileInbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.UUID;

public interface FileInboxRepository extends JpaRepository<FileInbox, UUID> {
	@Modifying
	@Query(value = """
				INSERT INTO file_inbox (event_id, processed_at)
				VALUES (:eventId, :processedAt) ON CONFLICT (event_id) DO NOTHING
				""", nativeQuery = true)
	void insertIfNotExists(@Param("eventId") UUID eventId,
	                       @Param("processedAt") LocalDateTime processedAt);
}
