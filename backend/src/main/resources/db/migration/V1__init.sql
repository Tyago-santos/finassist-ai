-- FinAssist AI - schema inicial
create extension if not exists "pgcrypto";

create table users (
    id uuid primary key,
    name varchar(120) not null,
    email varchar(180) not null,
    password_hash varchar(255) not null,
    currency varchar(3) not null default 'BRL',
    locale varchar(10) not null default 'pt-BR',
    theme varchar(10) not null default 'dark',
    emergency_fund_months integer not null default 6,
    emergency_fund_saved numeric(15, 2) not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);
create unique index ux_users_email on users (lower(email));

create table refresh_tokens (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    token_hash varchar(128) not null,
    expires_at timestamptz not null,
    revoked boolean not null default false,
    created_at timestamptz not null default now()
);
create unique index ux_refresh_token_hash on refresh_tokens (token_hash);
create index ix_refresh_user on refresh_tokens (user_id);

create table accounts (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    type varchar(30) not null,
    initial_balance numeric(15, 2) not null default 0,
    color varchar(20) not null default '#48d890',
    icon varchar(40),
    archived boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_accounts_user on accounts (user_id, archived);

create table categories (
    id uuid primary key,
    user_id uuid references users (id) on delete cascade,
    name varchar(80) not null,
    type varchar(10) not null,
    color varchar(20) not null default '#48d890',
    icon varchar(40),
    essential boolean not null default false,
    archived boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_categories_user on categories (user_id, type, archived);

create table transactions (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    account_id uuid not null references accounts (id),
    category_id uuid references categories (id),
    description varchar(180) not null,
    amount numeric(15, 2) not null check (amount > 0),
    type varchar(10) not null,
    transaction_date date not null,
    notes varchar(1000),
    status varchar(20) not null default 'CONFIRMED',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);
create index ix_transactions_user_date on transactions (user_id, transaction_date desc);
create index ix_transactions_user_category on transactions (user_id, category_id);
create index ix_transactions_account on transactions (account_id);

create table budgets (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    category_id uuid not null references categories (id),
    reference_month date not null,
    limit_amount numeric(15, 2) not null check (limit_amount > 0),
    alert_50 boolean not null default true,
    alert_80 boolean not null default true,
    alert_100 boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create unique index ux_budget_user_category_month on budgets (user_id, category_id, reference_month);

create table financial_goals (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    description varchar(500),
    target_amount numeric(15, 2) not null check (target_amount > 0),
    saved_amount numeric(15, 2) not null default 0,
    deadline date,
    status varchar(20) not null default 'ACTIVE',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_goals_user on financial_goals (user_id, status);

create table subscriptions (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    amount numeric(15, 2) not null check (amount > 0),
    frequency varchar(20) not null default 'MONTHLY',
    billing_day integer not null default 1,
    category_id uuid references categories (id),
    account_id uuid references accounts (id),
    status varchar(20) not null default 'ACTIVE',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_subscriptions_user on subscriptions (user_id, status);

create table debts (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    creditor varchar(120),
    original_amount numeric(15, 2) not null check (original_amount > 0),
    outstanding_amount numeric(15, 2) not null check (outstanding_amount >= 0),
    interest_rate numeric(7, 4) not null default 0,
    installments integer not null default 1,
    installment_amount numeric(15, 2),
    due_date date,
    status varchar(20) not null default 'ACTIVE',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_debts_user on debts (user_id, status);

create table debt_payments (
    id uuid primary key,
    debt_id uuid not null references debts (id) on delete cascade,
    amount numeric(15, 2) not null check (amount > 0),
    paid_at date not null,
    note varchar(500),
    created_at timestamptz not null default now()
);
create index ix_debt_payments_debt on debt_payments (debt_id, paid_at desc);

create table assets (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    type varchar(30) not null default 'OTHER',
    value numeric(15, 2) not null default 0,
    notes varchar(500),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_assets_user on assets (user_id);

create table liabilities (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    type varchar(30) not null default 'OTHER',
    value numeric(15, 2) not null default 0,
    notes varchar(500),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_liabilities_user on liabilities (user_id);

create table purchase_plans (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    name varchar(120) not null,
    total_amount numeric(15, 2) not null check (total_amount > 0),
    target_date date,
    payment_method varchar(20) not null default 'CASH',
    installments integer not null default 1,
    monthly_amount numeric(15, 2),
    created_at timestamptz not null default now()
);

create table financial_journal (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    transaction_id uuid references transactions (id) on delete set null,
    reason varchar(200),
    planned boolean not null default true,
    notes varchar(1000),
    created_at timestamptz not null default now()
);
create index ix_journal_user on financial_journal (user_id, created_at desc);



create table ai_conversations (
    id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    title varchar(200) not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index ix_conversations_user on ai_conversations (user_id, updated_at desc);

create table ai_messages (
    id uuid primary key,
    conversation_id uuid not null references ai_conversations (id) on delete cascade,
    role varchar(20) not null,
    content text not null,
    tools_used varchar(500),
    created_at timestamptz not null default now()
);
create index ix_messages_conversation on ai_messages (conversation_id, created_at);
