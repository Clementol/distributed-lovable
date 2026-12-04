package com.codingshuttle.distributed_lovable.workspace_service.consumer;

import com.codingshuttle.distributed_lovable.common_lib.event.FileStoreRequestEvent;
import com.codingshuttle.distributed_lovable.common_lib.event.FileStoreResponseEvent;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProcessedEvent;
import com.codingshuttle.distributed_lovable.workspace_service.entity.ProcessedEventRepository;
import com.codingshuttle.distributed_lovable.workspace_service.service.ProjectFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileStorageConsumer {

    private final ProjectFileService projectFileService;
    private final ProcessedEventRepository processedEventRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    @KafkaListener(topics = "file-storage-request-event", groupId = "workspace-group")
    public void consumeFileEvent(FileStoreRequestEvent fileStoreRequestEvent) {

        // Idempotency Check
        if (processedEventRepository.existsById(fileStoreRequestEvent.sagaId())) {
            log.info("Duplicate Saga detected: {}. Resending previous ACK", fileStoreRequestEvent.sagaId());
            sendResponse(fileStoreRequestEvent, true, null);
            return;
        }

        try {

            log.info("Saving file: {}", fileStoreRequestEvent.filePath());
            projectFileService.saveFile(
                    fileStoreRequestEvent.projectId(),
                    fileStoreRequestEvent.filePath(),
                    fileStoreRequestEvent.content()
            );
            processedEventRepository.save(new ProcessedEvent(
                    fileStoreRequestEvent.sagaId(), LocalDateTime.now()));

            sendResponse(fileStoreRequestEvent, true, null);
        } catch (RuntimeException e) {
            log.error("Error Saving File {}", e.getMessage());
            sendResponse(fileStoreRequestEvent, false, e.getMessage());
        }
    }

    private void sendResponse(FileStoreRequestEvent req, boolean success, String error) {
        FileStoreResponseEvent fileStoreResponseEvent =  FileStoreResponseEvent.builder()
                .sagaId(req.sagaId())
                .projectId(req.projectId())
                .success(success)
                .errorMessage(error)
                .build();
        kafkaTemplate.send("file-store-responses", fileStoreResponseEvent);
    }
}
