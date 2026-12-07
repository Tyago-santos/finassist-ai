# Arquitetura — FinAssist AI

## Visão geral

O FinAssist AI é um monólito modular com dois artefatos implantáveis:

```text
Angular SPA  ──/api──►  Spring Boot  ──JDBC──►  PostgreSQL
                              │
                              └──►  Gemini (Spring AI) ou assistente rule-based
```

- **Backend**: um único processo Spring Boot, organizado por domínio. Não há chamadas entre serviços; cada módulo expõe serviços e controllers próprios.
- **Frontend**: SPA Angular com rotas lazy, estado local baseado em signals e um único `ApiService` como contrato HTTP.
- **Banco**: schema versionado por Flyway, com `ddl-auto=validate`.

## Módulos do backend

| Pacote | Responsabilidade |
| --- | --- |
| `auth` | Registro, login, refresh, logout e emissão de JWT |
| `user` | Perfil, preferências e exclusão de conta |
| `account` | Contas financeiras e saldos |
| `category` | Categorias globais e por usuário, arquivamento |
| `transaction` | Lançamentos, filtros, paginação e resumo |
| `budget` | Orçamentos mensais por categoria |
| `goal` | Metas e aportes |
| `subscription` | Assinaturas e recorrências |
| `debt` | Dívidas, parcelas e simulação de quitação |
| `asset` | Ativos e passivos (patrimônio) |
| `journal` | Diário financeiro e análise de texto |
| `planning` | Reserva de emergência e simulação de compras |
| `dashboard` | Agregação do dashboard em uma chamada |
| `report` | Relatório mensal e exportação CSV |
| `ai` | Chat, ferramentas financeiras, classificação e providers |
| `shared` | Segurança, tratamento de erros, paginação, entidades base |

Cada módulo segue o mesmo desenho: `Entity` + `Repository` + `Service` + `Controller` + DTOs (`record`). As regras de negócio ficam nos serviços; controllers apenas validam, delegam e traduzem HTTP.

## Isolamento por usuário

- O JWT carrega o `userId`; o filtro de segurança monta um `UserPrincipal`.
- Serviços de domínio recebem o usuário autenticado via `CurrentUser` e filtram todas as consultas por `user_id`.
- Entidades de domínio usam `UUID userId` diretamente, sem relacionamento JPA para o usuário.
- Categorias padrão são globais (`user_id IS NULL`) e somente leitura para usuários.
- Testes de integração cobrem acesso cruzado entre dois usuários.

## Autenticação

1. `POST /api/auth/register` ou `/login` valida credenciais e emite access token (curto) + refresh token (persistido).
2. Access token é enviado como `Authorization: Bearer ...`.
3. `POST /api/auth/refresh` rotaciona o refresh token e emite um novo par.
4. `POST /api/auth/logout` invalida o refresh token.
5. O frontend guarda a sessão em `localStorage` e o interceptor renova automaticamente em `401`.

Senhas usam BCrypt. Segredos vêm de variáveis de ambiente (`JWT_SECRET`, `GEMINI_API_KEY`).

## Modelo de dados

Tabelas principais (todas com `id UUID`, `created_at`, `updated_at` e soft delete quando aplicável):

- `users`, `refresh_tokens`
- `accounts`, `categories`, `transactions`
- `budgets`, `goals`, `subscriptions`, `debts`, `assets`
- `journal_entries`
- `chat_conversations`, `chat_messages`

Regras relevantes:

- Valores monetários em `numeric`/`BigDecimal`.
- `transactions.type` (`INCOME`/`EXPENSE`) e vínculo com conta e categoria.
- Orçamentos únicos por usuário + categoria + mês.
- Categorias padrão globais criadas na migração `V2`.
- Soft delete com `deleted_at` e `@SQLRestriction`.

## Dashboard

`GET /api/dashboard?month=YYYY-MM&months=6` retorna em uma chamada:

- totais do mês e variações percentuais;
- série de evolução (receitas, despesas e saldo);
- despesas agrupadas por categoria;
- progresso das metas;
- sugestão do assistente;
- transações recentes.

O frontend não recalcula regras de negócio; apenas formata os valores.

## IA

### Providers

```text
AI_PROVIDER=gemini     → SpringAiAssistant + GeminiConfig (ChatClient + tools)
AI_PROVIDER=openai     → SpringAiAssistant + OpenAiConfig
AI_PROVIDER=rule-based → RuleBasedAssistant (sem chamadas externas)
```

O contrato é `AssistantEngine.answer(question)`. O `ChatService` persiste conversas e mensagens e usa o engine ativo.

### Ferramentas financeiras

`FinancialTools` expõe 10 métodos anotados com `@Tool`, todos escopados pelo usuário autenticado:

- resumo financeiro;
- gastos por categoria;
- movimentações do mês;
- comparação mensal;
- orçamentos;
- metas;
- assinaturas;
- dívidas;
- simulação de economia;
- previsão.

O system prompt proíbe inventar valores, alterar dados e usar Markdown. O agente responde apenas com base no retorno das ferramentas.

### Fallback determinístico

O `RuleBasedAssistant` interpreta a intenção por palavras-chave e monta respostas com os mesmos serviços financeiros. É o modo usado nos testes e permite rodar o produto sem chave externa.

### Classificação de transações

`ClassificationService` normaliza o texto livre, identifica receita/despesa, categoria e valor por regras determinísticas. O endpoint `POST /api/ai/classify` alimenta o formulário de nova transação.

## Frontend

- `core/`: modelos, `ApiService`, autenticação, interceptor, guard, tema e toasts.
- `shared/`: ícones SVG, gráfico de linha, donut, barra de progresso, modal e empty state.
- `layout/`: shell autenticado com sidebar fixa, ações de conta e roteamento.
- `pages/`: dashboard, transações, contas, categorias, orçamentos, metas, assinaturas, dívidas, planejamento, patrimônio, relatórios, assistente, configurações, login e registro.

Rotas autenticadas usam `loadComponent`; o guard redireciona para `/login` sem sessão. O tema é aplicado por classe no `body` e persistido localmente.

## Erros e observabilidade

- `GlobalExceptionHandler` padroniza respostas (`timestamp`, `status`, `code`, `message`, `path`, `fieldErrors`).
- Actuator expõe `health`, `info` e `metrics`.
- Logs de aplicação em nível `INFO`; SQL em `WARN`.
- Swagger/OpenAPI em `/swagger-ui.html` e `/v3/api-docs`.

## Infraestrutura

- `infrastructure/docker/docker-compose.dev.yml`: somente PostgreSQL para desenvolvimento.
- `infrastructure/docker/docker-compose.yml`: Postgres + backend + frontend Nginx.
- Backend e frontend têm Dockerfiles multi-stage.
- O Nginx serve a SPA com fallback para `index.html` e faz proxy de `/api` e `/actuator`.

## Decisões e trade-offs

- **Monólito modular** em vez de microserviços: menor custo operacional e transações locais.
- **JPA** para produtividade e mapeamento explícito, com `open-in-view=false`.
- **Flyway** como fonte da verdade, evitando divergência entre entidades e schema.
- **IA opcional**: o produto continua funcional sem provedor externo.
- **Sem gamificação**: escopo removido explicitamente; nenhuma tabela, endpoint ou elemento de UI de conquistas.
- **Gemini como padrão**: `gemini-3.5-flash-lite` é o modelo flash-lite disponível na API; o identificador é configurável.
