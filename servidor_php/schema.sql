-- Rode DENTRO do banco que você já tem (selecione-o no Beekeeper antes). Ex.: olfy ou tsi_004.

CREATE TABLE IF NOT EXISTS pedidos (
  id INT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(160) NOT NULL,
  total_centavos INT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'pendente',   -- pendente | pago | cancelado
  stripe_session VARCHAR(120),
  itens_json TEXT,
  endereco VARCHAR(255),
  codigo_rastreio VARCHAR(40),
  transportadora VARCHAR(40),
  criado_em DATETIME NOT NULL,
  pago_em DATETIME NULL
);

CREATE TABLE IF NOT EXISTS assinaturas (
  id INT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(160) NOT NULL,
  plano VARCHAR(20) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'pendente',   -- pendente | ativa | cancelada
  stripe_session VARCHAR(120),
  stripe_subscription VARCHAR(120),
  criado_em DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS rastreio_eventos (
  id INT AUTO_INCREMENT PRIMARY KEY,
  pedido_id INT NOT NULL,
  data DATETIME NOT NULL,
  status VARCHAR(120) NOT NULL,
  local VARCHAR(120) DEFAULT ''
);
