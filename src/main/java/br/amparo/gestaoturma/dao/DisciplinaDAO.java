package br.amparo.gestaoturma.dao;

import br.amparo.gestaoturma.model.Disciplina;
import br.amparo.gestaoturma.model.Usuario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DisciplinaDAO {

    private static final String DB_URL = "jdbc:sqlite:gestao_turma.db";

    public DisciplinaDAO() {
        inicializarTabelas();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void inicializarTabelas() {
        String sql1 = """
            CREATE TABLE IF NOT EXISTS disciplinas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                descricao TEXT
            )
            """;

        String sql2 = """
            CREATE TABLE IF NOT EXISTS professor_disciplinas (
                professor_id INTEGER NOT NULL,
                disciplina_id INTEGER NOT NULL,
                PRIMARY KEY (professor_id, disciplina_id),
                FOREIGN KEY (professor_id) REFERENCES usuarios(id) ON DELETE CASCADE,
                FOREIGN KEY (disciplina_id) REFERENCES disciplinas(id) ON DELETE CASCADE
            )
            """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql1);
            stmt.execute(sql2);
        } catch (SQLException e) {
            System.err.println("✗ Erro ao criar tabelas de disciplinas: " + e.getMessage());
        }
    }

    public boolean inserir(Disciplina d) {
        String sql = "INSERT INTO disciplinas (nome, descricao) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, d.nome());
            pstmt.setString(2, d.descricao());
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir disciplina: " + e.getMessage());
            return false;
        }
    }

    public int inserirRetornandoId(Disciplina d) {
        String sql = "INSERT INTO disciplinas (nome, descricao) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, d.nome());
            pstmt.setString(2, d.descricao());
            int affected = pstmt.executeUpdate();
            if (affected == 0) return -1;
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            return -1;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir disciplina (retornando id): " + e.getMessage());
            return -1;
        }
    }

    public List<Disciplina> listarTodos() {
        List<Disciplina> lista = new ArrayList<>();
        String sql = "SELECT * FROM disciplinas ORDER BY nome";
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                lista.add(new Disciplina(rs.getInt("id"), rs.getString("nome"), rs.getString("descricao")));
            }
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar disciplinas: " + e.getMessage());
        }
        return lista;
    }

    public boolean associarProfessorDisciplina(int professorId, int disciplinaId) {
        String sql = "INSERT OR IGNORE INTO professor_disciplinas (professor_id, disciplina_id) VALUES (?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, professorId);
            pstmt.setInt(2, disciplinaId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao associar professor-disciplina: " + e.getMessage());
            return false;
        }
    }

    public List<Disciplina> listarPorProfessor(int professorId) {
        List<Disciplina> lista = new ArrayList<>();
        String sql = "SELECT d.id, d.nome, d.descricao FROM disciplinas d JOIN professor_disciplinas pd ON d.id = pd.disciplina_id WHERE pd.professor_id = ? ORDER BY d.nome";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, professorId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) lista.add(new Disciplina(rs.getInt("id"), rs.getString("nome"), rs.getString("descricao")));
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar disciplinas por professor: " + e.getMessage());
        }
        return lista;
    }
}
