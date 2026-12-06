package com.finassist.ai.service;

import com.finassist.ai.dto.AssistantReply;
import com.finassist.ai.tools.FinancialTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@ConditionalOnProperty(name = "finassist.ai.provider", havingValue = "openai")
public class SpringAiAssistant implements AssistantEngine {

    private final ChatClient chatClient;

    public SpringAiAssistant(ChatModel chatModel, FinancialTools financialTools) {
        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem("""
                        Você é o FinAssist, um assistente financeiro consultivo em português do Brasil.
                        Regras obrigatórias:
                        - Use exclusivamente os dados retornados pelas ferramentas financeiras.
                        - Nunca invente valores, categorias, metas ou movimentações.
                        - Não execute nem sugira alterações financeiras sem confirmação explícita do usuário.
                        - Não faça julgamentos sobre o comportamento do usuário.
                        - Apresente premissas e limitações em previsões e simulações.
                        - Responda de forma objetiva, com valores em reais e referência ao período analisado.
                        """)
                .defaultTools(financialTools)
                .build();
    }

    @Override
    public AssistantReply answer(String question) {
        String content = chatClient.prompt().user(question).call().content();
        String period = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR")));
        return new AssistantReply(content, List.of("spring-ai-tool-calling"), period);
    }
}
