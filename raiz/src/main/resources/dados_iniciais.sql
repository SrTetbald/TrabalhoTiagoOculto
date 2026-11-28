-- Script SQL de apoio para criação do banco e inserção das contas pré-cadastradas da comissão (SGHA)
-- Observação: O sistema também popula esses dados automaticamente via DAO caso a tabela esteja vazia.

CREATE DATABASE IF NOT EXISTS sgha CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sgha;

-- Membros da Comissão / Coordenação / Secretaria
INSERT INTO membros_comissao (id, username, senha, nomeCompleto, dataCriacaoCadastro) VALUES
(1, 'cmendes', '123456', 'Prof. Carlos Mendes', NOW()),
(2, 'apatricia', '123456', 'Profa. Ana Patrícia', NOW()),
(3, 'rmarques', '123456', 'Prof. Roberto Marques', NOW()),
(4, 'tfranca', 'admin123', 'Prof. Tiago França', NOW()),
(5, 'msecretaria', '123456', 'Marcos Vinícius', NOW()),
(6, 'hsouza', '123456', 'Profa. Helena Souza', NOW());

-- Mandatos / Atuações na Comissão (5 ativos e 1 expirado para teste de bloqueio de vigência)
INSERT INTO atuacoes_comissao (id, membro_id, perfil, dataInicio, dataValidade, ativo) VALUES
(1, 1, 'COMISSAO_EXTENSAO', DATE_SUB(CURDATE(), INTERVAL 2 MONTH), DATE_ADD(CURDATE(), INTERVAL 10 MONTH), 1),
(2, 2, 'COMISSAO_COMPLEMENTAR', DATE_SUB(CURDATE(), INTERVAL 2 MONTH), DATE_ADD(CURDATE(), INTERVAL 10 MONTH), 1),
(3, 3, 'COMISSAO_ESTAGIO', DATE_SUB(CURDATE(), INTERVAL 2 MONTH), DATE_ADD(CURDATE(), INTERVAL 10 MONTH), 1),
(4, 4, 'COORDENADOR', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), NULL, 1),
(5, 5, 'SECRETARIO', DATE_SUB(CURDATE(), INTERVAL 1 YEAR), NULL, 1),
(6, 6, 'COMISSAO_ESTAGIO', DATE_SUB(CURDATE(), INTERVAL 2 YEAR), DATE_SUB(CURDATE(), INTERVAL 1 DAY), 1);

