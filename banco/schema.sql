-- =====================================================================
--  OLFY PARFUMS — banco de dados (SQLite / Room)
--  Este arquivo é a REFERÊNCIA do modelo. No app, quem cria as tabelas
--  é o Room (classes em data/Entities.kt) — nomes de tabelas, colunas,
--  chaves estrangeiras e índices são os mesmos das entidades.
--  Diferenças: as cláusulas CHECK e as VIEWs existem só aqui; no app essas
--  regras são garantidas pelo código (ex.: o DAO só baixa estoque se
--  quantidade >= pedido) e as consultas das views estão nos DAOs.
--  Pode ser aberto no DB Browser for SQLite para conferir.
-- =====================================================================
PRAGMA foreign_keys = ON;

-- ---------------------------------------------------------------------
-- 1. ACESSO
-- ---------------------------------------------------------------------
CREATE TABLE adm (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nome        TEXT    NOT NULL,
    email       TEXT    NOT NULL,
    senha_hash  TEXT    NOT NULL,                 -- NUNCA a senha pura
    ativo       INTEGER NOT NULL DEFAULT 1,
    criado_em   INTEGER NOT NULL                  -- epoch em milissegundos
);
CREATE UNIQUE INDEX index_adm_email ON adm(email);

CREATE TABLE usuario (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nome        TEXT    NOT NULL,
    email       TEXT    NOT NULL,
    cpf         TEXT,                             -- só dígitos; a tela de login aceita "E-mail ou CPF"
    telefone    TEXT,
    senha_hash  TEXT    NOT NULL,
    ativo       INTEGER NOT NULL DEFAULT 1,
    criado_em   INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_usuario_email ON usuario(email);
CREATE UNIQUE INDEX index_usuario_cpf   ON usuario(cpf);   -- vários NULL são permitidos

-- ---------------------------------------------------------------------
-- 2. CATÁLOGO
-- ---------------------------------------------------------------------
CREATE TABLE marca (
    id    INTEGER PRIMARY KEY AUTOINCREMENT,
    nome  TEXT NOT NULL
);
CREATE UNIQUE INDEX index_marca_nome ON marca(nome);

CREATE TABLE categoria (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    nome             TEXT    NOT NULL,            -- Nichos, Árabes, Designers, Nacionais...
    descricao        TEXT    NOT NULL DEFAULT '',
    ativo            INTEGER NOT NULL DEFAULT 1,  -- botão "Ativo/Inativo" do painel
    marcas_destaque  TEXT    NOT NULL DEFAULT '', -- campo "Marcas" do FormCategoria
    imagem_res       TEXT                         -- nome do drawable, ex.: p_homeintense
);
CREATE UNIQUE INDEX index_categoria_nome ON categoria(nome);

CREATE TABLE nota_olfativa (
    id    INTEGER PRIMARY KEY AUTOINCREMENT,
    nome  TEXT NOT NULL
);
CREATE UNIQUE INDEX index_nota_olfativa_nome ON nota_olfativa(nome);

CREATE TABLE categoria_nota (
    categoria_id  INTEGER NOT NULL REFERENCES categoria(id)     ON DELETE CASCADE,
    nota_id       INTEGER NOT NULL REFERENCES nota_olfativa(id) ON DELETE CASCADE,
    PRIMARY KEY (categoria_id, nota_id)
);
CREATE INDEX index_categoria_nota_nota_id ON categoria_nota(nota_id);

CREATE TABLE produto (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    nome           TEXT    NOT NULL,
    marca_id       INTEGER NOT NULL REFERENCES marca(id)     ON DELETE RESTRICT,
    categoria_id   INTEGER NOT NULL REFERENCES categoria(id) ON DELETE RESTRICT,
    preco          REAL,                          -- preço base (100 ml). NULL = "Consulte"
    descricao      TEXT    NOT NULL DEFAULT '',
    tags           TEXT    NOT NULL DEFAULT '',   -- "floral doce" (usado na busca)
    cor_hex        TEXT    NOT NULL DEFAULT '#F4B6C2',
    imagem_res     TEXT,                          -- nome do drawable (imagens que vêm no app)
    imagem_uri     TEXT,                          -- arquivo escolhido pelo admin na galeria
    destaque       INTEGER NOT NULL DEFAULT 0,    -- aparece em "Mais vendidos" na Home
    ativo          INTEGER NOT NULL DEFAULT 1,    -- exclusão lógica (preserva histórico de pedidos)
    criado_em      INTEGER NOT NULL,
    atualizado_em  INTEGER NOT NULL
);
CREATE INDEX index_produto_marca_id     ON produto(marca_id);
CREATE INDEX index_produto_categoria_id ON produto(categoria_id);
CREATE UNIQUE INDEX index_produto_nome_marca_id_categoria_id ON produto(nome, marca_id, categoria_id);

CREATE TABLE produto_nota (
    produto_id  INTEGER NOT NULL REFERENCES produto(id)       ON DELETE CASCADE,
    nota_id     INTEGER NOT NULL REFERENCES nota_olfativa(id) ON DELETE CASCADE,
    ordem       INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (produto_id, nota_id)
);
CREATE INDEX index_produto_nota_nota_id ON produto_nota(nota_id);

-- tamanhos de venda (a tela de detalhes oferece 50 ml e 100 ml)
CREATE TABLE produto_variacao (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    produto_id  INTEGER NOT NULL REFERENCES produto(id) ON DELETE CASCADE,
    tamanho_ml  INTEGER NOT NULL,
    preco       REAL    NOT NULL,
    ativo       INTEGER NOT NULL DEFAULT 1
);
CREATE UNIQUE INDEX index_produto_variacao_produto_id_tamanho_ml ON produto_variacao(produto_id, tamanho_ml);

-- ---------------------------------------------------------------------
-- 3. ESTOQUE (administrado pelo adm)
-- ---------------------------------------------------------------------
CREATE TABLE adm_estoque (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    variacao_id        INTEGER NOT NULL REFERENCES produto_variacao(id) ON DELETE CASCADE,
    quantidade         INTEGER NOT NULL DEFAULT 0 CHECK (quantidade >= 0),
    quantidade_minima  INTEGER NOT NULL DEFAULT 3,     -- alerta de reposição
    preco_custo        REAL,
    adm_id             INTEGER REFERENCES adm(id) ON DELETE SET NULL,  -- último adm que mexeu
    atualizado_em      INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_adm_estoque_variacao_id ON adm_estoque(variacao_id);
CREATE INDEX index_adm_estoque_adm_id ON adm_estoque(adm_id);

CREATE TABLE estoque_movimento (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    variacao_id  INTEGER NOT NULL REFERENCES produto_variacao(id) ON DELETE CASCADE,
    tipo         TEXT    NOT NULL CHECK (tipo IN ('ENTRADA','SAIDA','AJUSTE')),
    quantidade   INTEGER NOT NULL,
    motivo       TEXT    NOT NULL DEFAULT '',
    pedido_id    INTEGER,                                          -- preenchido nas saídas por venda
    adm_id       INTEGER REFERENCES adm(id) ON DELETE SET NULL,
    criado_em    INTEGER NOT NULL
);
CREATE INDEX index_estoque_movimento_variacao_id ON estoque_movimento(variacao_id);

-- ---------------------------------------------------------------------
-- 4. CARRINHO, FAVORITOS
-- ---------------------------------------------------------------------
CREATE TABLE carrinho (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id     INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    status         TEXT    NOT NULL DEFAULT 'ABERTO',
    criado_em      INTEGER NOT NULL,
    atualizado_em  INTEGER NOT NULL
);
CREATE INDEX index_carrinho_usuario_id ON carrinho(usuario_id);

CREATE TABLE carrinho_item (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    carrinho_id     INTEGER NOT NULL REFERENCES carrinho(id)         ON DELETE CASCADE,
    variacao_id     INTEGER NOT NULL REFERENCES produto_variacao(id) ON DELETE CASCADE,
    quantidade      INTEGER NOT NULL CHECK (quantidade > 0),
    preco_unitario  REAL    NOT NULL,                -- preço no momento em que entrou no carrinho
    preco_antigo    REAL                             -- preço riscado (promoção)
);
CREATE UNIQUE INDEX index_carrinho_item_carrinho_id_variacao_id ON carrinho_item(carrinho_id, variacao_id);
CREATE INDEX index_carrinho_item_variacao_id ON carrinho_item(variacao_id);

CREATE TABLE favorito (
    usuario_id  INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    produto_id  INTEGER NOT NULL REFERENCES produto(id) ON DELETE CASCADE,
    criado_em   INTEGER NOT NULL,
    PRIMARY KEY (usuario_id, produto_id)
);
CREATE INDEX index_favorito_produto_id ON favorito(produto_id);

-- ---------------------------------------------------------------------
-- 5. PEDIDOS E PAGAMENTO
-- ---------------------------------------------------------------------
CREATE TABLE pedido (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    numero              INTEGER NOT NULL,            -- exibido como #00987
    usuario_id          INTEGER NOT NULL REFERENCES usuario(id) ON DELETE RESTRICT,
    status              TEXT    NOT NULL DEFAULT 'PAGAMENTO_APROVADO',
        -- PAGAMENTO_APROVADO | EM_PREPARACAO | ENVIADO | ENTREGUE | CANCELADO  (tela "Acompanhar pedido")
    subtotal            REAL    NOT NULL,
    desconto            REAL    NOT NULL DEFAULT 0,
    frete               REAL    NOT NULL DEFAULT 0,
    total               REAL    NOT NULL,
    metodo_pagamento    TEXT    NOT NULL,            -- CARTAO | PIX | BOLETO
    criado_em           INTEGER NOT NULL,
    atualizado_em       INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_pedido_numero ON pedido(numero);
CREATE INDEX index_pedido_usuario_id ON pedido(usuario_id);
CREATE INDEX index_pedido_criado_em  ON pedido(criado_em);

-- "foto" do que foi vendido: nome/marca/preço ficam gravados mesmo se o perfume mudar ou for excluído
CREATE TABLE pedido_item (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    pedido_id       INTEGER NOT NULL REFERENCES pedido(id) ON DELETE CASCADE,
    produto_id      INTEGER REFERENCES produto(id)          ON DELETE SET NULL,
    variacao_id     INTEGER REFERENCES produto_variacao(id) ON DELETE SET NULL,
    nome_produto    TEXT    NOT NULL,
    marca           TEXT    NOT NULL,
    tamanho_ml      INTEGER NOT NULL,
    preco_unitario  REAL    NOT NULL,
    quantidade      INTEGER NOT NULL CHECK (quantidade > 0)
);
CREATE INDEX index_pedido_item_pedido_id  ON pedido_item(pedido_id);
CREATE INDEX index_pedido_item_produto_id ON pedido_item(produto_id);

-- Nunca grave número completo do cartão nem CVV. Só os 4 últimos dígitos.
CREATE TABLE pagamento (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    pedido_id     INTEGER NOT NULL REFERENCES pedido(id) ON DELETE CASCADE,
    metodo        TEXT    NOT NULL,                  -- CARTAO | PIX | BOLETO
    status        TEXT    NOT NULL DEFAULT 'APROVADO',
    valor         REAL    NOT NULL,
    pais          TEXT    NOT NULL DEFAULT 'Brasil', -- spinner da tela de pagamento
    cartao_final  TEXT,                              -- ex.: "4242"
    criado_em     INTEGER NOT NULL
);
CREATE INDEX index_pagamento_pedido_id ON pagamento(pedido_id);

-- ---------------------------------------------------------------------
-- 6. QUIZ
-- ---------------------------------------------------------------------
-- cada coluna guarda o índice (0..3) da opção escolhida em cada etapa
CREATE TABLE quiz_resultado (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id     INTEGER NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    familia        INTEGER NOT NULL,   -- 1: Família olfativa (define o perfil do resultado)
    ocasiao        INTEGER NOT NULL,   -- 2
    intensidade    INTEGER NOT NULL,   -- 3
    clima          INTEGER NOT NULL,   -- 4
    personalidade  INTEGER NOT NULL,   -- 5
    preferencia    INTEGER NOT NULL,   -- 6
    perfil         TEXT    NOT NULL,   -- "Floral elegante", "Doce envolvente"...
    criado_em      INTEGER NOT NULL
);
CREATE INDEX index_quiz_resultado_usuario_id ON quiz_resultado(usuario_id);

-- =====================================================================
--  CONSULTAS PRONTAS (o app usa as equivalentes nos DAOs)
-- =====================================================================

-- Total do carrinho de um usuário (substitui a coluna "total preço")
CREATE VIEW v_carrinho_total AS
SELECT c.id AS carrinho_id, c.usuario_id,
       SUM(ci.quantidade)                      AS quantidade,
       SUM(ci.quantidade * ci.preco_unitario)  AS total
FROM carrinho c
LEFT JOIN carrinho_item ci ON ci.carrinho_id = c.id
GROUP BY c.id;

-- Catálogo "achatado" (o que a Home / lista de perfumes mostram)
CREATE VIEW v_produto AS
SELECT p.id, p.nome, m.nome AS marca, c.nome AS categoria, p.preco, p.descricao,
       p.tags, p.cor_hex, p.imagem_res, p.imagem_uri, p.destaque
FROM produto p
JOIN marca m     ON m.id = p.marca_id
JOIN categoria c ON c.id = p.categoria_id
WHERE p.ativo = 1;

-- Estoque abaixo do mínimo (alerta para o adm)
CREATE VIEW v_estoque_baixo AS
SELECT p.nome, m.nome AS marca, v.tamanho_ml, e.quantidade, e.quantidade_minima
FROM adm_estoque e
JOIN produto_variacao v ON v.id = e.variacao_id
JOIN produto p          ON p.id = v.produto_id
JOIN marca m            ON m.id = p.marca_id
WHERE e.quantidade <= e.quantidade_minima AND p.ativo = 1;

-- =====================================================================
--  DADOS DE EXEMPLO (no app, o Seed.kt faz isso a partir do Catalogo atual)
-- =====================================================================
INSERT INTO categoria (nome, descricao, ativo, marcas_destaque, imagem_res) VALUES
 ('Nichos',    'Perfumes de nicho, exclusivos e raros.',     1, 'Dior, Carolina Herrera, Xerjoff',  'p_homeintense'),
 ('Árabes',    'Fragrâncias árabes intensas e marcantes.',   1, 'Lattafa, Khadlaj, Maison Alhambra','p_lattafa'),
 ('Designers', 'Grandes marcas internacionais.',             1, 'Calvin Klein, Versace, Givenchy',  'p_ckone'),
 ('Nacionais', 'Perfumes nacionais de altas qualidade.',     1, 'Natura, O Boticário, Eudora',      'p_luna');

INSERT INTO marca (nome) VALUES ('O Boticário'), ('Lattafa'), ('Dior');

INSERT INTO nota_olfativa (nome) VALUES ('Jasmim'), ('Rosa'), ('Baunilha'), ('Oud'), ('Âmbar');

INSERT INTO produto (nome, marca_id, categoria_id, preco, tags, cor_hex, imagem_res, destaque, criado_em, atualizado_em) VALUES
 ('Liz',        1, 4, 189.90, 'floral frutal', '#F2A65A', 'p_liz',     1, 1730000000000, 1730000000000),
 ('Lattafa',    2, 2, 189.90, 'oud âmbar',     '#A03A2E', 'p_lattafa', 0, 1730000000000, 1730000000000),
 ('Home Intense',3,1, 899.90, 'amadeirado',    '#C98A3A', 'p_homeintense',0,1730000000000,1730000000000);

INSERT INTO produto_variacao (produto_id, tamanho_ml, preco) VALUES
 (1,100,189.90),(1,50,117.74),(2,100,189.90),(2,50,117.74),(3,100,899.90),(3,50,557.94);

INSERT INTO adm_estoque (variacao_id, quantidade, quantidade_minima, atualizado_em) VALUES
 (1,20,3,1730000000000),(2,20,3,1730000000000),(3,2,3,1730000000000),
 (4,20,3,1730000000000),(5,20,3,1730000000000),(6,20,3,1730000000000);

INSERT INTO produto_nota (produto_id, nota_id, ordem) VALUES (1,1,0),(1,2,1),(1,3,2),(2,4,0),(2,5,1);

-- =====================================================================
--  CONSULTAS DO DASHBOARD ADMINISTRATIVO
-- =====================================================================
-- Total de vendas / nº de pedidos / nº de usuários (cards do topo)
--   SELECT COALESCE(SUM(total),0) FROM pedido WHERE status <> 'CANCELADO';
--   SELECT COUNT(*) FROM pedido;
--   SELECT COUNT(*) FROM usuario;
--
-- Vendas dos últimos 7 dias (gráfico de linha)
--   SELECT strftime('%d/%m', criado_em/1000, 'unixepoch', 'localtime') AS dia, SUM(total)
--   FROM pedido WHERE criado_em >= :desde AND status <> 'CANCELADO' GROUP BY dia ORDER BY MIN(criado_em);
--
-- Mais vendidos (top 3)
--   SELECT nome_produto, marca, SUM(quantidade) AS vendas
--   FROM pedido_item pi JOIN pedido p ON p.id = pi.pedido_id
--   WHERE p.status <> 'CANCELADO'
--   GROUP BY produto_id, nome_produto, marca ORDER BY vendas DESC LIMIT 3;

-- ============================================================ ASSINATURAS (Clube Olfy) - versão 2 do banco
CREATE TABLE IF NOT EXISTS assinatura (
  id            INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  usuario_id    INTEGER NOT NULL,
  plano         TEXT NOT NULL,                 -- essencial | premium | luxo
  preco         REAL NOT NULL,                 -- valor mensal na contratação
  status        TEXT NOT NULL DEFAULT 'ATIVA', -- ATIVA | CANCELADA
  origem        TEXT NOT NULL DEFAULT 'STRIPE',-- STRIPE | DEMO
  servidor_id   INTEGER NOT NULL DEFAULT -1,
  criado_em     INTEGER NOT NULL,
  cancelado_em  INTEGER,
  FOREIGN KEY (usuario_id) REFERENCES usuario(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS index_assinatura_usuario_id ON assinatura(usuario_id);
CREATE INDEX IF NOT EXISTS index_assinatura_status ON assinatura(status);
