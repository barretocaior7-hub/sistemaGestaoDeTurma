-- Script de Criação do Banco de Dados SQLite
-- Gestão de Turma - Sala de Aula Digital

-- Tabela de Alunos
CREATE TABLE IF NOT EXISTS alunos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome TEXT NOT NULL,
    idade INTEGER NOT NULL,
    nota REAL NOT NULL CHECK(nota >= 0 AND nota <= 10),
    data_cadastro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Índice para melhorar performance em consultas
CREATE INDEX IF NOT EXISTS idx_nome ON alunos(nome);

-- Dados de exemplo (opcional)
-- INSERT INTO alunos (nome, idade, nota) VALUES 
-- ('João Silva', 16, 8.5),
-- ('Maria Santos', 17, 9.2),
-- ('Pedro Oliveira', 15, 5.8);
