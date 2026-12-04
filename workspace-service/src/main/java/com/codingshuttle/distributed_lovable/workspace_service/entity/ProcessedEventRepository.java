package com.codingshuttle.distributed_lovable.workspace_service.entity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}