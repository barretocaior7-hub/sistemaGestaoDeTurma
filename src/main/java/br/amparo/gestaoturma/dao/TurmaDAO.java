package br.amparo.gestaoturma.dao;

import br.amparo.gestaoturma.model.Turma;
import br.amparo.gestaoturma.model.Aluno;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO para gerenciar turmas e associação turma<->aluno.
 */
public class TurmaDAO {

    private static final String DB_URL = "jdbc:sqlite:gestao_turma.db";

    public TurmaDAO() {
        inicializarTabela();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void inicializarTabela() {
        String sql1 = """
            CREATE TABLE IF NOT EXISTS turmas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                descricao TEXT,
                data_criacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;

        String sql2 = """
            CREATE TABLE IF NOT EXISTS turma_alunos (
                turma_id INTEGER NOT NULL,
                aluno_id INTEGER NOT NULL,
                PRIMARY KEY (turma_id, aluno_id),
                FOREIGN KEY (turma_id) REFERENCES turmas(id) ON DELETE CASCADE,
                FOREIGN KEY (aluno_id) REFERENCES alunos(id) ON DELETE CASCADE
            )
            """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql1);
            stmt.execute(sql2);
        } catch (SQLException e) {
            System.err.println("✗ Erro ao criar tabelas de turmas: " + e.getMessage());
        }
    }

    public boolean inserir(Turma turma) {
        String sql = "INSERT INTO turmas (nome, descricao) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, turma.nome());
            pstmt.setString(2, turma.descricao());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir turma: " + e.getMessage());
            return false;
        }
    }

    public List<Turma> listarTodos() {
        List<Turma> lista = new ArrayList<>();
        String sql = "SELECT * FROM turmas ORDER BY nome";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Turma t = new Turma(rs.getInt("id"), rs.getString("nome"), rs.getString("descricao"));
                lista.add(t);
            }
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar turmas: " + e.getMessage());
        }
        return lista;
    }

    public boolean inserirAlunoTurma(int turmaId, int alunoId) {
        String sql = "INSERT OR IGNORE INTO turma_alunos (turma_id, aluno_id) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, turmaId);
            pstmt.setInt(2, alunoId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao associar aluno à turma: " + e.getMessage());
            return false;
        }
    }

    public boolean removerAlunoTurma(int turmaId, int alunoId) {
        String sql = "DELETE FROM turma_alunos WHERE turma_id = ? AND aluno_id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, turmaId);
            pstmt.setInt(2, alunoId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao remover aluno da turma: " + e.getMessage());
            return false;
        }
    }

    public List<Aluno> listarAlunosPorTurma(int turmaId) {
        List<Aluno> lista = new ArrayList<>();
        String sql = "SELECT a.id, a.nome, a.idade, a.nota FROM alunos a JOIN turma_alunos ta ON a.id = ta.aluno_id WHERE ta.turma_id = ? ORDER BY a.nome";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, turmaId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Aluno a = new Aluno(rs.getInt("id"), rs.getString("nome"), rs.getInt("idade"), rs.getDouble("nota"));
                lista.add(a);
            }
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar alunos por turma: " + e.getMessage());
        }
        return lista;
    }

    /**
     * Atualiza os dados de uma turma existente.
     */
    public boolean atualizar(Turma turma) {
        String sql = "UPDATE turmas SET nome = ?, descricao = ? WHERE id = ?";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, turma.nome());
            pstmt.setString(2, turma.descricao());
            pstmt.setInt(3, turma.id());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao atualizar turma: " + e.getMessage());
            return false;
        }
    }
}
