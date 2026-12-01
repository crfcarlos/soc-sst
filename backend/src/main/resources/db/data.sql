-- Dados iniciais para testes locais/homologação no MySQL

INSERT INTO colaboradores (id, nome, matricula, cargo, data_validade_aso, ativo)
VALUES
    ('11111111-1111-1111-1111-111111111101', 'Ana Paula Souza',     'MAT-1001', 'Técnica em Segurança do Trabalho', DATE_ADD(CURRENT_DATE, INTERVAL 8 MONTH), TRUE),
    ('11111111-1111-1111-1111-111111111102', 'Carlos Eduardo Lima', 'MAT-1002', 'Operador de Caldeira',             DATE_SUB(CURRENT_DATE, INTERVAL 15 DAY),  TRUE),
    ('11111111-1111-1111-1111-111111111103', 'Mariana Costa',       'MAT-1003', 'Engenheira de Segurança',          DATE_ADD(CURRENT_DATE, INTERVAL 1 YEAR),  FALSE)
ON DUPLICATE KEY UPDATE
    nome = VALUES(nome),
    cargo = VALUES(cargo),
    data_validade_aso = VALUES(data_validade_aso),
    ativo = VALUES(ativo);

INSERT INTO epis (id, codigo, descricao, ca, ativo)
VALUES
    ('22222222-2222-2222-2222-222222222201', 'EPI-CAP-01', 'Capacete de Segurança Classe B',    'CA-31469', TRUE),
    ('22222222-2222-2222-2222-222222222202', 'EPI-LUV-10', 'Luva Isolante de Borracha NR-10',   'CA-28102', TRUE),
    ('22222222-2222-2222-2222-222222222203', 'EPI-OCU-99', 'Óculos de Proteção Antigo (Inativo)', 'CA-10294', FALSE)
ON DUPLICATE KEY UPDATE
    descricao = VALUES(descricao),
    ca = VALUES(ca),
    ativo = VALUES(ativo);

INSERT INTO entregas_epi (id, matricula_colaborador, epi_id, data_entrega, status)
VALUES
    ('33333333-3333-3333-3333-333333333301', 'MAT-1001', '22222222-2222-2222-2222-222222222201', NOW(), 'ENTREGUE')
ON DUPLICATE KEY UPDATE
    status = VALUES(status);
