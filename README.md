# FinAssist AI

Gestão financeira pessoal com dashboard, planejamento e um assistente de IA conectado aos dados reais do usuário. Monólito modular em Spring Boot, frontend Angular standalone e PostgreSQL.

## Stack

| Camada | Tecnologia |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway, springdoc OpenAPI |
| Banco | PostgreSQL 16 |
| IA | Spring AI 1.1 (Google Gemini via `spring-ai-google-genai`) + fallback determinístico |
| Frontend | Angular 20 (standalone + signals), Reactive Forms, SCSS, Inter |
| Testes | JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL) |
| Infra | Docker multi-stage, Nginx e Docker Compose |

## Funcionalidades

- Cadastro, login e sessão com JWT (access token + refresh token rotativo).
- Dashboard com saldo, receitas, despesas, economia, evolução mensal, gastos por categoria, metas e transações recentes.
- Transações com filtros, paginação e classificação assistida por IA a partir de texto livre.
- Contas, categorias, orçamentos mensais, metas, assinaturas, dívidas e patrimônio.
- Planejamento: reserva de emergência, simulação de compras e diário financeiro.
- Relatórios mensais com exportação CSV.
- Assistente financeiro em chat: consulta e simula usando ferramentas sobre os dados do usuário, sem alterar registros.
- Tema escuro/claro, layout responsivo e notificações em tela.

> A gamificação (conquistas, pontos, streaks) foi removida do produto por decisão de escopo.

## Como rodar em desenvolvimento

Pré-requisitos: Java 21, Node.js 20+ e Docker.

### 1. Banco de dados

```bash
docker compose -f infrastructure/docker/docker-compose.dev.yml up -d
```

PostgreSQL em `localhost:5432`, banco/usuário/senha `finassist`.

### 2. Backend

Com o assistente Gemini (padrão):

```bash
export GEMINI_API_KEY="sua-chave"
export AI_PROVIDER=gemini
export AI_MODEL=gemini-3.5-flash-lite
cd backend
mvn spring-boot:run
```

Sem chave de IA (assistente determinístico local):

```bash
cd backend
AI_PROVIDER=rule-based mvn spring-boot:run
```

O backend sobe em `http://localhost:8080`. As migrações Flyway e o usuário de demonstração são criados automaticamente.

### 3. Frontend

```bash
cd frontend
npm ci
npm start
```

Aplicação em `http://localhost:4200`, com proxy `/api` para `localhost:8080`.

### Conta de demonstração

- E-mail: `tiago@finassist.ai`
- Senha: `FinAssist@123`

Os dados demo podem ser desativados com `DEMO_DATA=false`.

## Assistente de IA

O backend suporta dois providers:

| `AI_PROVIDER` | Comportamento |
| --- | --- |
| `gemini` (padrão) | Usa Gemini com tool calling sobre os dados financeiros reais do usuário. Exige `GEMINI_API_KEY`. |
| `rule-based` | Respostas determinísticas calculadas a partir dos mesmos serviços financeiros. Não exige chave. |

Variáveis:

```bash
AI_PROVIDER=gemini
GEMINI_API_KEY=...
AI_MODEL=gemini-3.5-flash-lite
```

Observação: o modelo solicitado `gemini-3.6-flash-lite` não existe na API pública do Gemini (retorna 404). O modelo disponível mais próximo é `gemini-3.5-flash-lite`, usado como padrão. O nome pode ser trocado por `AI_MODEL`.

O agente só consulta e simula; não cria, edita ou exclui lançamentos. Todas as ferramentas recebem o usuário autenticado e respeitam o isolamento por `userId`.

## Docker (produção)

```bash
cp .env.example .env
# edite .env: JWT_SECRET, senha do banco e GEMINI_API_KEY
docker compose -f infrastructure/docker/docker-compose.yml up --build -d
```

- Frontend (Nginx): `http://localhost:8081`
- Backend: `http://localhost:8080`
- O Nginx faz proxy de `/api` e `/actuator` para o backend.

O arquivo `.env` é ignorado pelo Git. Nunca versione segredos.

## Testes

```bash
cd backend
mvn test
```

Os testes de integração usam Testcontainers com PostgreSQL 16 e forçam `finassist.ai.provider=rule-based`, então não precisam de chave de IA. O Docker precisa estar em execução.

## API e documentação

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`

## Estrutura

```text
finassist-ai/
├── backend/                  # Spring Boot (monólito modular)
│   └── src/main/java/com/finassist/
│       ├── auth/ user/       # autenticação e perfil
│       ├── account/ category/ transaction/ budget/ goal/
│       ├── subscription/ debt/ asset/ journal/ planning/
│       ├── dashboard/ report/
│       ├── ai/               # chat, tools, providers, classificação
│       └── shared/           # segurança, erros, paginação, base entity
├── frontend/                 # Angular standalone + signals
│   └── src/app/
│       ├── core/             # models, api, auth, tema, toasts
│       ├── shared/           # ícones, gráficos, modal, progresso
│       ├── layout/           # shell autenticado (sidebar + conteúdo)
│       └── pages/            # 16 telas
├── infrastructure/docker/    # compose de dev e de produção
└── docs/                     # arquitetura
```

## Segurança e privacidade

- Senhas com BCrypt.
- JWT assinado com segredo configurável; refresh token persistido e rotativo.
- Toda consulta e escrita é filtrada pelo usuário autenticado.
- Validação de entrada com Bean Validation e respostas de erro padronizadas.
- CORS restrito por configuração (`CORS_ORIGINS`).
- Valores monetários em `BigDecimal`; identificadores em `UUID`.
- Soft delete nas entidades de domínio.

## Decisões de projeto

- Monólito modular com pacotes por domínio, sem microserviços.
- Flyway como fonte da verdade do schema (`ddl-auto=validate`).
- Categorias padrão globais (`user_id` nulo) + categorias por usuário.
- IA opcional em tempo de execução: a aplicação funciona sem provedor externo.
- Sem gamificação, conforme escopo final do produto.

Mais detalhes em [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
