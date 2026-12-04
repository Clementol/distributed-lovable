package com.codingshuttle.distributed_lovable.intelligence_service.service.impl;

import com.codingshuttle.distributed_lovable.common_lib.enums.ChatEventStatus;
import com.codingshuttle.distributed_lovable.common_lib.event.FileStoreRequestEvent;
import com.codingshuttle.distributed_lovable.intelligence_service.client.WorkspaceClient;
import com.codingshuttle.distributed_lovable.intelligence_service.dto.chat.StreamResponse;
import com.codingshuttle.distributed_lovable.intelligence_service.entity.*;
import com.codingshuttle.distributed_lovable.common_lib.enums.ChatEventType;
import com.codingshuttle.distributed_lovable.common_lib.enums.MessageRole;
import com.codingshuttle.distributed_lovable.intelligence_service.llm.LlmResponseParser;
import com.codingshuttle.distributed_lovable.intelligence_service.llm.PromptUtils;
import com.codingshuttle.distributed_lovable.intelligence_service.llm.advisors.FileTreeContextAdvisor;
import com.codingshuttle.distributed_lovable.intelligence_service.llm.tools.CodeGenerationTools;
import com.codingshuttle.distributed_lovable.intelligence_service.repository.*;
import com.codingshuttle.distributed_lovable.common_lib.security.AuthUtil;
import com.codingshuttle.distributed_lovable.intelligence_service.service.AiGenerationService;
import com.codingshuttle.distributed_lovable.intelligence_service.service.UsageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiGenerationServiceImpl implements AiGenerationService {

    private final ChatClient chatClient;
    private final AuthUtil authUtil;

    private final FileTreeContextAdvisor fileTreeContextAdvisor;
    private final LlmResponseParser llmResponseParser;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ChatEventRepository chatEventRepository;
    private final UsageService usageService;
    private final WorkspaceClient workspaceClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

//    private static  final Pattern FILE_TAG_PATTERN = Pattern.compile("<file path=\"([^\"]+)\">(.*?)</file>", Pattern.DOTALL);

    @Override
    @PreAuthorize("@security.canEditProject(#projectId)")
    public Flux<StreamResponse> streamResponse(String userMessage, Long projectId) {
        usageService.checkDailyTokenUsage();
        Long userId = authUtil.getCurrentUser();
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String jwtToken = authentication != null
                && authentication.getCredentials() instanceof String token
                ? token
                : null;

        String authorization =  "Bearer " + jwtToken;


        ChatSession chatSession = createChatSessionIfNotExists(projectId, userId);

        Map<String, Object> advisorParams = Map.of(
                "userId", userId,
                "projectId", projectId,
                "authorization", authorization

        );

        StringBuilder fullResponseBuffer = new StringBuilder();

        CodeGenerationTools codeGenerationTools = new CodeGenerationTools(projectId, workspaceClient, authorization);

        AtomicReference<Long>  startTime = new AtomicReference<>(System.currentTimeMillis());
        AtomicReference<Long> endTime = new AtomicReference<>(0L);
        AtomicReference<Usage> usageAtomicReference = new AtomicReference<>();


        Flux<StreamResponse> chatStream = chatClient.prompt()
                .system(PromptUtils.CODE_GENERATION_SYSTEM_PROMPT)
                .user(userMessage)
                .tools(codeGenerationTools)
                .advisors(advisorSpec -> {
                    advisorSpec.params(advisorParams);
                    advisorSpec.advisors(fileTreeContextAdvisor);
                })
                .stream()
                .chatResponse()
                .filter(response -> {
                    String text = response.getResult().getOutput().getText();
                    return text != null && !text.isBlank();
                })
                .doOnNext( chatResponse -> {
                    if (chatResponse.getResult() != null && !chatResponse.getResults().isEmpty()) {

                        String content = chatResponse.getResult().getOutput().getText();

                        if (content != null && !content.isEmpty() && endTime.get() == 0) {
                            endTime.set(System.currentTimeMillis());
                        }

                        usageAtomicReference.set(chatResponse.getMetadata().getUsage());
                        fullResponseBuffer.append(content);
                    }
                })
                .doOnComplete(() -> {
                    Schedulers.boundedElastic().schedule(() -> {
//                        parseAndSaveFiles(fullResponseBuffer.toString(), projectId);
                        long duration = (endTime.get() - startTime.get()) / 1000;
                        finalizeChats(userMessage, chatSession, fullResponseBuffer.toString(), duration, usageAtomicReference.get(), userId);
                    });
                })
                .doOnError(error -> log.error("Error during streaming for project - {} . PROJECT ID = {}", error, projectId))
                .map(response -> {
                    if (response.getResult() != null && !response.getResults().isEmpty()) {
                        String text = response.getResult().getOutput().getText();
                        return new StreamResponse(text != null ? text : "");
                    }
                    return new StreamResponse("");
                });

        Flux<StreamResponse> heartbeatStream = Flux.interval(Duration.ofSeconds(20))
                .map(tick -> {
                    return new StreamResponse("", true); // heartbeat = true
                })
                .takeUntilOther(chatStream.ignoreElements());

        return Flux.merge(chatStream, heartbeatStream);
    }

    private void finalizeChats(String userMessage, ChatSession chatSession, String fullText, Long duration, Usage usage, Long userId) {
        Long projectId = chatSession.getId().getProjectId();

        int promptTokens = 0;
        int completionTokens = 0;
        if (usage != null) {
            promptTokens = usage.getPromptTokens();
            completionTokens = usage.getCompletionTokens();
            int totalTokens = usage.getTotalTokens();
            usageService.recordTokenUsage(userId, totalTokens);
        }
        // Save the User message
        chatMessageRepository.save(
                ChatMessage.builder()
                        .chatSession(chatSession)
                        .content(userMessage)
                        .role(MessageRole.USER)
                        .tokensUsed(promptTokens)
                        .build()
        );

        ChatMessage assistantChatMessage = ChatMessage.builder()
                .role(MessageRole.ASSISTANT)
                .content("Assistant Message here.")
                .chatSession(chatSession)
                .tokensUsed(completionTokens)
                .build();

        assistantChatMessage = chatMessageRepository.save(assistantChatMessage);

        List<ChatEvent> chatEventList = llmResponseParser.parseChatEvents(fullText, assistantChatMessage);

        chatEventList.addFirst(ChatEvent.builder()
                        .type(ChatEventType.THOUGHT)
                        .status(ChatEventStatus.CONFIRMED)
                        .chatMessage(assistantChatMessage)
                        .content("Thoughts for "+duration+"s")
                        .sequenceOrder(0)
                .build());

        chatEventList.stream()
                .filter(e -> e.getType() == ChatEventType.FILE_EDIT)
                .forEach(e -> {
                    String sagaId = UUID.randomUUID().toString();
                    e.setSagaId(sagaId);
//                        projectFileService.saveFile(projectId, e.getFilePath(), e.getContent()) TODO - KAFKA
                    FileStoreRequestEvent fileStoreRequestEvent = new FileStoreRequestEvent(
                            projectId, sagaId, e.getFilePath(), e.getContent(), userId
                    );
                    log.info("Storage Event Sent for the path {}", e.getFilePath());
                    kafkaTemplate.send("file-storage-request-event", "prject-"+projectId, fileStoreRequestEvent);
                });
        chatEventRepository.saveAll(chatEventList);
    }

    private ChatSession createChatSessionIfNotExists(Long projectId, Long userId) {
        ChatSessionId chatSessionId = new ChatSessionId(projectId, userId);
        ChatSession chatSession = chatSessionRepository.findById(chatSessionId).orElse(null);

        if (chatSession == null) {
            chatSession = ChatSession.builder()
                    .id(chatSessionId)

                    .build();
             chatSession = chatSessionRepository.save(chatSession);
        }
        return chatSession;

    }
}









