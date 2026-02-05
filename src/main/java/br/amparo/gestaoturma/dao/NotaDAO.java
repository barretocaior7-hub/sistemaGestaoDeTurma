package br.amparo.gestaoturma.dao;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DAO para persistir notas por aluno e disciplina.
 */
public class NotaDAO {

    private static final String DB_URL = "jdbc:sqlite:gestao_turma.db";

    public NotaDAO() {
        inicializar();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void inicializar() {
        String sql = """
            CREATE TABLE IF NOT EXISTS notas (
                aluno_id INTEGER NOT NULL,
                disciplina_id INTEGER NOT NULL,
                u1 REAL DEFAULT 0.0,
                u2 REAL DEFAULT 0.0,
                u3 REAL DEFAULT 0.0,
                PRIMARY KEY(aluno_id, disciplina_id)
            )
            """;
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inicializar tabela de notas: " + e.getMessage());
        }
    }

    public Map<Integer, Double[]> carregarNotasParaAluno(int alunoId) {
        Map<Integer, Double[]> mapa = new HashMap<>();
        String sql = "SELECT disciplina_id, u1, u2, u3 FROM notas WHERE aluno_id = ?";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alunoId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int discId = rs.getInt("disciplina_id");
                    Double[] vals = new Double[] { rs.getDouble("u1"), rs.getDouble("u2"), rs.getDouble("u3") };
                    mapa.put(discId, vals);
                }
            }
        } catch (SQLException e) {
            System.err.println("✗ Erro ao carregar notas do aluno " + alunoId + ": " + e.getMessage());
        }
        return mapa;
    }

    public void salvarNotasParaAluno(int alunoId, Map<Integer, Double[]> mapa) {
        String sql = "INSERT OR REPLACE INTO notas (aluno_id, disciplina_id, u1, u2, u3) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (Map.Entry<Integer, Double[]> e : mapa.entrySet()) {
                Integer discId = e.getKey();
                Double[] vals = e.getValue();
                ps.setInt(1, alunoId);
                ps.setInt(2, discId);
                ps.setDouble(3, vals[0] == null ? 0.0 : vals[0]);
                ps.setDouble(4, vals[1] == null ? 0.0 : vals[1]);
                ps.setDouble(5, vals[2] == null ? 0.0 : vals[2]);
                ps.addBatch();
            }
            ps.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            System.err.println("✗ Erro ao salvar notas do aluno " + alunoId + ": " + e.getMessage());
        }
    }
}
