package com.payshield.investigation.Repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payshield.investigation.Entity.ProcessedEvent;

public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, UUID> {

    boolean existsByEventId(UUID eventId);
}