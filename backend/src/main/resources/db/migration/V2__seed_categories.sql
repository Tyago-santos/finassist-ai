-- Categorias padrão (globais, user_id nulo) e conquistas
insert into categories (id, user_id, name, type, color, icon, essential) values
    ('11111111-1111-4111-8111-111111111101', null, 'Salário', 'INCOME', '#48d890', 'wallet', false),
    ('11111111-1111-4111-8111-111111111102', null, 'Freelance', 'INCOME', '#88d048', 'briefcase', false),
    ('11111111-1111-4111-8111-111111111103', null, 'Investimentos', 'INCOME', '#20b880', 'trending-up', false),
    ('11111111-1111-4111-8111-111111111104', null, 'Vendas', 'INCOME', '#60e0a0', 'tag', false),
    ('11111111-1111-4111-8111-111111111105', null, 'Outros', 'INCOME', '#8ba39a', 'plus', false),
    ('11111111-1111-4111-8111-111111111201', null, 'Alimentação', 'EXPENSE', '#88d048', 'utensils', true),
    ('11111111-1111-4111-8111-111111111202', null, 'Transporte', 'EXPENSE', '#48d890', 'car', true),
    ('11111111-1111-4111-8111-111111111203', null, 'Moradia', 'EXPENSE', '#20b880', 'home', true),
    ('11111111-1111-4111-8111-111111111204', null, 'Saúde', 'EXPENSE', '#60e0a0', 'heart', true),
    ('11111111-1111-4111-8111-111111111205', null, 'Educação', 'EXPENSE', '#88d050', 'book', false),
    ('11111111-1111-4111-8111-111111111206', null, 'Lazer', 'EXPENSE', '#30b880', 'gamepad', false),
    ('11111111-1111-4111-8111-111111111207', null, 'Assinaturas', 'EXPENSE', '#18b878', 'repeat', false),
    ('11111111-1111-4111-8111-111111111208', null, 'Compras', 'EXPENSE', '#48d898', 'shopping-bag', false),
    ('11111111-1111-4111-8111-111111111209', null, 'Contas', 'EXPENSE', '#209868', 'file-text', true),
    ('11111111-1111-4111-8111-111111111210', null, 'Outros', 'EXPENSE', '#8ba39a', 'more-horizontal', false);
