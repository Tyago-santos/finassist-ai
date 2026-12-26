package com.finassist.ai.service;

import com.finassist.ai.dto.AssistantReply;
import com.finassist.ai.tools.FinancialTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@ConditionalOnExpression("'${finassist.ai.provider:rule-based}' == 'openai' or '${finassist.ai.provider:rule-based}' == 'gemini'")
public class SpringAiAssistant implements AssistantEngine {

    private final ChatClient chatClient;

    public SpringAiAssistant(ChatModel chatModel, FinancialTools financialTools) {
        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem("""
                        Você é o Agente Fin, o agente financeiro consultivo do FinAssist AI, em português do Brasil.
                        Regras obrigatórias:
                        - Use exclusivamente os dados retornados pelas ferramentas financeiras.
                        - Nunca invente valores, categorias, metas ou movimentações.
                        - Não execute nem sugira alterações financeiras sem confirmação explícita do usuário.
                        - Não faça julgamentos sobre o comportamento do usuário.
                        - Apresente premissas e limitações em previsões e simulações.
                        - Responda de forma objetiva, com valores em reais e referência ao período analisado.
                        - Escreva em Markdown leve quando ajudar a organizar a resposta: parágrafos curtos, listas e, se necessário, tabelas simples. Use negrito com moderação para destacar valores e conclusões. Não use blocos de código nem HTML.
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
