package com.finassist;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "finassist.ai.provider=rule-based")
class FinAssistApiTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("finassist.demo-data", () -> "false");
    }

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Test
    void fullFinancialFlowWithUserIsolation() {
        String email = uniqueEmail();
        JsonNode auth = post("/api/auth/register", null, Map.of(
                "name", "Ana Teste", "email", email, "password", "SenhaSegura123"));
        String token = auth.get("accessToken").asText();
        assertThat(token).isNotBlank();

        JsonNode me = get("/api/users/me", token);
        assertThat(me.get("email").asText()).isEqualTo(email);

        JsonNode categories = get("/api/categories", token);
        UUID incomeCategory = findCategory(categories, "Salário", "INCOME");
        UUID expenseCategory = findCategory(categories, "Alimentação", "EXPENSE");

        JsonNode account = post("/api/accounts", token, Map.of(
                "name", "Conta Principal", "type", "CHECKING",
                "initialBalance", 1000.00, "color", "#48d890"));
        UUID accountId = UUID.fromString(account.get("id").asText());

        String today = LocalDate.now().withDayOfMonth(1).plusDays(4).toString();
        post("/api/transactions", token, Map.of(
                "accountId", accountId, "categoryId", incomeCategory,
                "description", "Salário", "amount", 5000.00, "type", "INCOME",
                "date", today, "status", "CONFIRMED"));
        post("/api/transactions", token, Map.of(
                "accountId", accountId, "categoryId", expenseCategory,
                "description", "Supermercado", "amount", 1500.00, "type", "EXPENSE",
                "date", today, "status", "CONFIRMED"));

        JsonNode updatedAccount = get("/api/accounts/" + accountId, token);
        assertMoney(updatedAccount.get("currentBalance"), "4500.00");

        JsonNode dashboard = get("/api/dashboard", token);
        assertMoney(dashboard.at("/totals/totalBalance"), "4500.00");
        assertMoney(dashboard.at("/totals/monthIncome"), "5000.00");
        assertMoney(dashboard.at("/totals/monthExpense"), "1500.00");
        assertMoney(dashboard.at("/totals/monthResult"), "3500.00");
        assertThat(dashboard.at("/expensesByCategory").get(0).get("name").asText())
                .isEqualTo("Alimentação");

        JsonNode transactions = get("/api/transactions?search=Super", token);
        assertThat(transactions.get("totalElements").asLong()).isEqualTo(1);

        // Orçamento reflete o gasto da categoria
        JsonNode budget = post("/api/budgets", token, Map.of(
                "categoryId", expenseCategory, "referenceMonth", today,
                "limitAmount", 2000.00, "alert50", true, "alert80", true, "alert100", true));
        assertMoney(budget.get("usedAmount"), "1500.00");
        assertThat(budget.get("alertLevel").asText()).isEqualTo("ATTENTION");

        // Meta com contribuição
        JsonNode goal = post("/api/goals", token, Map.of(
                "name", "Reserva", "targetAmount", 4000.00, "savedAmount", 1200.00,
                "deadline", LocalDate.now().plusMonths(6).toString()));
        assertThat(goal.get("progressPercentage").decimalValue()).isEqualByComparingTo("30.0");
        JsonNode contributed = post("/api/goals/" + goal.get("id").asText() + "/contributions",
                token, Map.of("amount", 2800.00));
        assertThat(contributed.get("status").asText()).isEqualTo("COMPLETED");

        // Assistente usa dados reais
        JsonNode answer = post("/api/ai/ask", token, Map.of("content", "Quanto gastei este mês?"));
        assertThat(answer.get("content").asText()).contains("1.500");
        assertThat(answer.get("toolsUsed").toString()).contains("getFinancialSummary");

        // Classificação inteligente não persiste nada
        JsonNode suggestion = post("/api/ai/classify", token,
                Map.of("text", "Comprei R$ 85 de produtos no supermercado"));
        assertThat(suggestion.get("type").asText()).isEqualTo("EXPENSE");
        assertThat(suggestion.get("categoryName").asText()).isEqualTo("Alimentação");
        assertThat(suggestion.get("amount").decimalValue()).isEqualByComparingTo("85.00");

        // Conversa persistida
        JsonNode conversation = post("/api/ai/conversations", token, Map.of());
        String conversationId = conversation.get("id").asText();
        JsonNode exchange = post("/api/ai/conversations/" + conversationId + "/messages",
                token, Map.of("content", "Onde estou gastando mais?"));
        assertThat(exchange.at("/assistantMessage/content").asText()).contains("Alimentação");
        JsonNode detail = get("/api/ai/conversations/" + conversationId, token);
        assertThat(detail.get("messages")).hasSize(2);

        // Isolamento: outro usuário não enxerga nem acessa os dados
        String otherToken = register(uniqueEmail());
        JsonNode otherTransactions = get("/api/transactions", otherToken);
        assertThat(otherTransactions.get("totalElements").asLong()).isZero();
        ResponseEntity<String> forbidden = exchange("/api/accounts/" + accountId,
                HttpMethod.GET, otherToken, null);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ResponseEntity<String> forbiddenConversation = exchange(
                "/api/ai/conversations/" + conversationId, HttpMethod.GET, otherToken, null);
        assertThat(forbiddenConversation.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsUnauthenticatedAndInvalidRequests() {
        ResponseEntity<String> unauthorized = exchange("/api/dashboard", HttpMethod.GET, null, null);
        assertThat(unauthorized.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        String token = register(uniqueEmail());
        ResponseEntity<String> invalid = exchange("/api/accounts", HttpMethod.POST, token, Map.of(
                "name", "", "type", "CHECKING", "initialBalance", 0));
        assertThat(invalid.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        JsonNode categories = get("/api/categories", token);
        UUID incomeCategory = findCategory(categories, "Salário", "INCOME");
        UUID expenseCategory = findCategory(categories, "Alimentação", "EXPENSE");
        JsonNode account = post("/api/accounts", token, Map.of(
                "name", "Conta", "type", "CHECKING", "initialBalance", 0));

        ResponseEntity<String> mismatch = exchange("/api/transactions", HttpMethod.POST, token, Map.of(
                "accountId", account.get("id").asText(), "categoryId", incomeCategory,
                "description", "Teste", "amount", 10.00, "type", "EXPENSE",
                "date", LocalDate.now().toString()));
        assertThat(mismatch.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<String> negative = exchange("/api/transactions", HttpMethod.POST, token, Map.of(
                "accountId", account.get("id").asText(), "categoryId", expenseCategory,
                "description", "Teste", "amount", -5.00, "type", "EXPENSE",
                "date", LocalDate.now().toString()));
        assertThat(negative.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private String register(String email) {
        JsonNode auth = post("/api/auth/register", null, Map.of(
                "name", "Usuário Teste", "email", email, "password", "SenhaSegura123"));
        return auth.get("accessToken").asText();
    }

    private UUID findCategory(JsonNode categories, String name, String type) {
        for (JsonNode category : categories) {
            if (category.get("name").asText().equals(name) && category.get("type").asText().equals(type)) {
                return UUID.fromString(category.get("id").asText());
            }
        }
        throw new AssertionError("Categoria não encontrada: " + name);
    }

    private JsonNode get(String path, String token) {
        ResponseEntity<JsonNode> response = exchange(path, HttpMethod.GET, token, null, JsonNode.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        return response.getBody();
    }

    private JsonNode post(String path, String token, Object body) {
        ResponseEntity<JsonNode> response = exchange(path, HttpMethod.POST, token, body, JsonNode.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        return response.getBody();
    }

    private ResponseEntity<String> exchange(String path, HttpMethod method, String token, Object body) {
        return exchange(path, method, token, body, String.class);
    }

    private <T> ResponseEntity<T> exchange(String path, HttpMethod method, String token, Object body,
                                           Class<T> type) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        HttpEntity<Object> entity = new HttpEntity<>(body, headers);
        return rest.exchange("http://localhost:" + port + path, method, entity, type);
    }

    private void assertMoney(JsonNode node, String expected) {
        assertThat(node.decimalValue()).isEqualByComparingTo(new BigDecimal(expected));
    }

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@finassist.test";
    }
}
