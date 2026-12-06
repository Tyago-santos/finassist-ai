package com.finassist.ai.service;

import com.finassist.ai.dto.AssistantReply;
import com.finassist.ai.dto.ChatExchangeResponse;
import com.finassist.ai.dto.ConversationDetailResponse;
import com.finassist.ai.dto.ConversationResponse;
import com.finassist.ai.dto.MessageResponse;
import com.finassist.ai.memory.ChatConversation;
import com.finassist.ai.memory.ChatConversationRepository;
import com.finassist.ai.memory.ChatMessage;
import com.finassist.ai.memory.ChatMessageRepository;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final AssistantEngine assistantEngine;
    private final CurrentUser currentUser;

    public ChatService(ChatConversationRepository conversationRepository,
                       ChatMessageRepository messageRepository,
                       AssistantEngine assistantEngine,
                       CurrentUser currentUser) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.assistantEngine = assistantEngine;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> list() {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(currentUser.id()).stream()
                .map(c -> ConversationResponse.from(c, messageRepository.countByConversationId(c.getId())))
                .toList();
    }

    @Transactional
    public ConversationResponse create(String title) {
        ChatConversation conversation = new ChatConversation();
        conversation.setUserId(currentUser.id());
        if (title != null && !title.isBlank()) {
            conversation.setTitle(title.trim());
        }
        conversation = conversationRepository.save(conversation);
        return ConversationResponse.from(conversation, 0);
    }

    @Transactional(readOnly = true)
    public ConversationDetailResponse detail(UUID id) {
        ChatConversation conversation = find(id);
        return new ConversationDetailResponse(conversation.getId(), conversation.getTitle(),
                conversation.getCreatedAt(), conversation.getUpdatedAt(),
                messageRepository.findByConversationIdOrderByCreatedAtAsc(id).stream()
                        .map(MessageResponse::from).toList());
    }

    @Transactional
    public ChatExchangeResponse send(UUID conversationId, String content) {
        ChatConversation conversation = find(conversationId);
        long previousCount = messageRepository.countByConversationId(conversationId);

        ChatMessage userMessage = new ChatMessage();
        userMessage.setConversationId(conversationId);
        userMessage.setRole("USER");
        userMessage.setContent(content.trim());
        userMessage = messageRepository.save(userMessage);

        AssistantReply reply = assistantEngine.answer(content);

        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setConversationId(conversationId);
        assistantMessage.setRole("ASSISTANT");
        assistantMessage.setContent(reply.content());
        assistantMessage.setToolsUsed(String.join(",", reply.toolsUsed()));
        assistantMessage = messageRepository.save(assistantMessage);

        if (previousCount == 0 && "Nova conversa".equals(conversation.getTitle())) {
            conversation.setTitle(truncate(content));
        }
        conversation.setUpdatedAt(Instant.now());
        conversationRepository.save(conversation);

        return new ChatExchangeResponse(MessageResponse.from(userMessage), MessageResponse.from(assistantMessage));
    }

    @Transactional
    public void delete(UUID id) {
        ChatConversation conversation = find(id);
        messageRepository.deleteByConversationId(id);
        conversationRepository.delete(conversation);
    }

    @Transactional(readOnly = true)
    public AssistantReply ask(String question) {
        return assistantEngine.answer(question);
    }

    private ChatConversation find(UUID id) {
        return conversationRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Conversa não encontrada."));
    }

    private String truncate(String value) {
        String clean = value.trim().replaceAll("\\s+", " ");
        return clean.length() <= 60 ? clean : clean.substring(0, 57) + "...";
    }
}
