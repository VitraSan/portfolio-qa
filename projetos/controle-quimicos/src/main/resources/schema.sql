CREATE TABLE produtos (
  id        BIGINT PRIMARY KEY,
  codigo    VARCHAR(20)  NOT NULL UNIQUE,
  descricao VARCHAR(100) NOT NULL,
  unidade   VARCHAR(5)   NOT NULL
);

CREATE TABLE lotes (
  id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  produto_id BIGINT        NOT NULL REFERENCES produtos (id),
  lote       VARCHAR(30)   NOT NULL,
  validade   DATE          NOT NULL,
  saldo      DECIMAL(12,3) NOT NULL CHECK (saldo >= 0),
  local      VARCHAR(10)   NOT NULL,
  UNIQUE (produto_id, lote, local)
);

CREATE TABLE requisicoes (
  id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  produto_id          BIGINT        NOT NULL REFERENCES produtos (id),
  quantidade          DECIMAL(12,3) NOT NULL CHECK (quantidade > 0),
  solicitante         VARCHAR       NOT NULL,
  setor               VARCHAR       NOT NULL,
  status              VARCHAR(10)   DEFAULT 'PENDENTE' NOT NULL
                      CHECK (status IN ('PENDENTE', 'ATENDIDA', 'CANCELADA')),
  criada_em           TIMESTAMP     NOT NULL,   -- sempre em UTC
  atendida_em         TIMESTAMP,
  cancelada_em        TIMESTAMP,
  motivo_cancelamento VARCHAR
);
CREATE INDEX requisicoes_status ON requisicoes (status, id);

-- Simula as movimentações de estoque registradas pelo ERP
CREATE TABLE movimentacoes (
  id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  produto_id    BIGINT        NOT NULL REFERENCES produtos (id),
  lote          VARCHAR(30)   NOT NULL,
  quantidade    DECIMAL(12,3) NOT NULL CHECK (quantidade > 0),
  consumido     DECIMAL(12,3) DEFAULT 0 NOT NULL,   -- quanto já fechou requisições (BUG-003)
  local_origem  VARCHAR(10)   NOT NULL,
  local_destino VARCHAR       NOT NULL,
  data          TIMESTAMP     NOT NULL,
  CHECK (consumido BETWEEN 0 AND quantidade)
);
