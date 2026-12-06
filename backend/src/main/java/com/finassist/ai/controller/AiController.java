package com.finassist.ai.controller;

import com.finassist.ai.dto.AssistantReply;
import com.finassist.ai.dto.ChatExchangeResponse;
import com.finassist.ai.dto.ClassifyRequest;
import com.finassist.ai.dto.ClassificationSuggestion;
import com.finassist.ai.dto.ConversationDetailResponse;
import com.finassist.ai.dto.ConversationResponse;
import com.finassist.ai.dto.CreateConversationRequest;
import com.finassist.ai.dto.SendMessageRequest;
import com.finassist.ai.service.ChatService;
import com.finassist.ai.service.ClassificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@Tag(name = "Assistente IA", description = "Assistente financeiro consultivo com ferramentas controladas")
public class AiController {

    private final ChatService chatService;
    private final ClassificationService classificationService;

    public AiController(ChatService chatService, ClassificationService classificationService) {
        this.chatService = chatService;
        this.classificationService = classificationService;
    }

    @GetMapping("/conversations")
    public List<ConversationResponse> conversations() {
        return chatService.list();
    }

    @PostMapping("/conversations")
    public ResponseEntity<ConversationResponse> create(
            @Valid @RequestBody(required = false) CreateConversationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatService.create(request == null ? null : request.title()));
    }

    @GetMapping("/conversations/{id}")
    public ConversationDetailResponse detail(@PathVariable UUID id) {
        return chatService.detail(id);
    }

    @PostMapping("/conversations/{id}/messages")
    public ChatExchangeResponse send(@PathVariable UUID id, @Valid @RequestBody SendMessageRequest request) {
        return chatService.send(id, request.content());
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        chatService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/ask")
    @Operation(summary = "Pergunta única ao assistente, sem persistir conversa")
    public AssistantReply ask(@Valid @RequestBody SendMessageRequest request) {
        return chatService.ask(request.content());
    }

    @PostMapping("/classify")
    @Operation(summary = "Sugere tipo, categoria, descrição e valor a partir de texto livre")
    public ClassificationSuggestion classify(@Valid @RequestBody ClassifyRequest request) {
        return classificationService.suggest(request.text());
    }
}
