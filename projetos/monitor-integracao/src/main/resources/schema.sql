-- Fila de integração: o MES grava, o ERP processa
CREATE TABLE integracoes (
  id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  ordem            VARCHAR(8)  NOT NULL,
  vin              CHAR(17)    NOT NULL,
  modelo           VARCHAR     NOT NULL,
  quantidade       INTEGER     NOT NULL CHECK (quantidade > 0),
  custo            DECIMAL(19,4) NOT NULL CHECK (custo >= 0),
  situacao_veiculo VARCHAR     DEFAULT '' NOT NULL,
  data_producao    DATE        NOT NULL,
  hora_producao    TIME        NOT NULL,
  status           VARCHAR(10) DEFAULT 'PENDENTE' NOT NULL
                   CHECK (status IN ('PENDENTE', 'INTEGRADO', 'ERRO')),
  motivo_erro      VARCHAR,
  tentativas       INTEGER     DEFAULT 0 NOT NULL,
  recebido_em      TIMESTAMP   NOT NULL,   -- sempre em UTC
  processado_em    TIMESTAMP,
  UNIQUE (ordem, vin)
);

CREATE INDEX idx_integracoes_status ON integracoes (status);
