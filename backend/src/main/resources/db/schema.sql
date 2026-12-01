-- Schema relacional MySQL 8 para SST API (Saúde e Segurança no Trabalho)

CREATE TABLE IF NOT EXISTS colaboradores (
    id                 CHAR(36)     NOT NULL,
    nome               VARCHAR(150) NOT NULL,
    matricula          VARCHAR(50)  NOT NULL,
    cargo              VARCHAR(120) NOT NULL,
    data_validade_aso  DATE         NOT NULL,
    ativo              BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_colaboradores PRIMARY KEY (id),
    CONSTRAINT uk_colaboradores_matricula UNIQUE (matricula)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS epis (
    id        CHAR(36)     NOT NULL,
    codigo    VARCHAR(50)  NOT NULL,
    descricao VARCHAR(200) NOT NULL,
    ca        VARCHAR(30)  NOT NULL,
    ativo     BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_epis PRIMARY KEY (id),
    CONSTRAINT uk_epis_codigo UNIQUE (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS entregas_epi (
    id                    CHAR(36)    NOT NULL,
    matricula_colaborador VARCHAR(50) NOT NULL,
    epi_id                CHAR(36)    NOT NULL,
    data_entrega          DATETIME    NOT NULL,
    status                VARCHAR(20) NOT NULL,
    CONSTRAINT pk_entregas_epi PRIMARY KEY (id),
    CONSTRAINT fk_entregas_epi_colaborador
        FOREIGN KEY (matricula_colaborador) REFERENCES colaboradores (matricula),
    CONSTRAINT fk_entregas_epi_epi
        FOREIGN KEY (epi_id) REFERENCES epis (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_entregas_epi_matricula ON entregas_epi (matricula_colaborador);
CREATE INDEX idx_entregas_epi_epi_id ON entregas_epi (epi_id);
