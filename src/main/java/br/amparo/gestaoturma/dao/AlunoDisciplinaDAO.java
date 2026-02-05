package br.amparo.gestaoturma.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO para associar quais disciplinas um aluno estuda.
 */
public class AlunoDisciplinaDAO {

    private static final String DB_URL = "jdbc:sqlite:gestao_turma.db";

    public AlunoDisciplinaDAO() {
        inicializar();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void inicializar() {
        String sql = """
            CREATE TABLE IF NOT EXISTS aluno_disciplinas (
                aluno_id INTEGER NOT NULL,
                disciplina_id INTEGER NOT NULL,
                PRIMARY KEY(aluno_id, disciplina_id),
                FOREIGN KEY (aluno_id) REFERENCES alunos(id) ON DELETE CASCADE,
                FOREIGN KEY (disciplina_id) REFERENCES disciplinas(id) ON DELETE CASCADE
            )
            """;
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inicializar tabela aluno_disciplinas: " + e.getMessage());
        }
    }

    public List<Integer> listarDisciplinasParaAluno(int alunoId) {
        List<Integer> lista = new ArrayList<>();
        String sql = "SELECT disciplina_id FROM aluno_disciplinas WHERE aluno_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alunoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(rs.getInt("disciplina_id"));
            }
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar disciplinas do aluno " + alunoId + ": " + e.getMessage());
        }
        return lista;
    }

    public void salvarDisciplinasParaAluno(int alunoId, List<Integer> disciplinaIds) {
        String del = "DELETE FROM aluno_disciplinas WHERE aluno_id = ?";
        String ins = "INSERT OR IGNORE INTO aluno_disciplinas (aluno_id, disciplina_id) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pDel = conn.prepareStatement(del); PreparedStatement pIns = conn.prepareStatement(ins)) {
            conn.setAutoCommit(false);
            pDel.setInt(1, alunoId);
            pDel.executeUpdate();
            for (Integer did : disciplinaIds) {
                pIns.setInt(1, alunoId);
                pIns.setInt(2, did);
                pIns.addBatch();
            }
            pIns.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            System.err.println("✗ Erro ao salvar disciplinas do aluno " + alunoId + ": " + e.getMessage());
        }
    }
}
