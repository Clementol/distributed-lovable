package com.codingshuttle.distributed_lovable.intelligence_service.controller;

import com.codingshuttle.distributed_lovable.intelligence_service.dto.chat.ChatRequest;
import com.codingshuttle.distributed_lovable.intelligence_service.dto.chat.ChatResponse;
import com.codingshuttle.distributed_lovable.intelligence_service.dto.chat.StreamResponse;
import com.codingshuttle.distributed_lovable.intelligence_service.service.AiGenerationService;
import com.codingshuttle.distributed_lovable.intelligence_service.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/chat")
public class ChatController {

    private final AiGenerationService aiGenerationService;
    private final ChatService chatService;

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<StreamResponse>> streamChat(
            @RequestBody ChatRequest request) {

//        log.info("Key loaded: {}", key != null ? "yes" : "no");
        return aiGenerationService.streamResponse(request.message(), request.projectId())
                .map(data -> ServerSentEvent.<StreamResponse>builder()
                        .data(data)
                        .build());
    }

    @GetMapping(value = "/projects/{projectId}")
    public ResponseEntity<List<ChatResponse>> getChatHistory(
            @PathVariable Long projectId) {

        return ResponseEntity.ok(chatService.getProjectChatHistory(projectId));
    }

}













