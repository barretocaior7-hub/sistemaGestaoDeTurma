package br.amparo.gestaoturma.dao;

import br.amparo.gestaoturma.model.Aluno;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Classe DAO (Data Access Object) para gerenciar operações de banco de dados
 * relacionadas aos Alunos.
 * 
 * Implementa o padrão CRUD:
 * - Create (Criar)
 * - Read (Ler)
 * - Update (Atualizar)
 * - Delete (Deletar)
 * 
 * @author Professor de Informática
 * @version 1.0
 */
public class AlunoDAO {
    
    // Caminho do arquivo do banco de dados SQLite
    private static final String DB_URL = "jdbc:sqlite:gestao_turma.db";
    
    /**
     * Construtor que inicializa o banco de dados.
     * Cria a tabela se não existir.
     */
    public AlunoDAO() {
        inicializarBanco();
    }
    
    /**
     * Estabelece conexão com o banco de dados SQLite.
     * 
     * @return Connection - objeto de conexão
     * @throws SQLException se houver erro na conexão
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }
    
    /**
     * Inicializa o banco de dados criando a tabela se não existir.
     * Executado automaticamente no construtor.
     */
    private void inicializarBanco() {
        String sql = """
            CREATE TABLE IF NOT EXISTS alunos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                idade INTEGER NOT NULL,
                nota REAL NOT NULL CHECK(nota >= 0 AND nota <= 10),
                data_cadastro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;
        
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            
            stmt.execute(sql);
            System.out.println("✓ Banco de dados inicializado com sucesso!");
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inicializar banco de dados: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Insere um novo aluno no banco de dados.
     * 
     * @param aluno Objeto Aluno a ser inserido
     * @return true se inserido com sucesso, false caso contrário
     */
    public boolean inserir(Aluno aluno) {
        String sql = "INSERT INTO alunos (nome, idade, nota) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, aluno.nome());
            pstmt.setInt(2, aluno.idade());
            pstmt.setDouble(3, aluno.nota());

            int linhasAfetadas = pstmt.executeUpdate();
            return linhasAfetadas > 0;

        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir aluno: " + e.getMessage());
            return false;
        }
    }

    /**
     * Insere um novo aluno e retorna o id gerado (ou -1 em falha).
     */
    public int inserirRetornandoId(Aluno aluno) {
        String sql = "INSERT INTO alunos (nome, idade, nota) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            pstmt.setString(1, aluno.nome());
            pstmt.setInt(2, aluno.idade());
            pstmt.setDouble(3, aluno.nota());

            int affected = pstmt.executeUpdate();
            if (affected == 0) return -1;

            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }

            return -1;

        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir aluno (retornando id): " + e.getMessage());
            return -1;
        }
    }
    
    /**
     * Lista todos os alunos cadastrados no banco de dados.
     * 
     * @return Lista de objetos Aluno
     */
    public List<Aluno> listarTodos() {
        List<Aluno> alunos = new ArrayList<>();
        String sql = "SELECT id, nome, idade, nota FROM alunos ORDER BY nome";
        
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Aluno aluno = new Aluno(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getInt("idade"),
                    rs.getDouble("nota")
                );
                alunos.add(aluno);
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar alunos: " + e.getMessage());
        }
        
        return alunos;
    }
    
    /**
     * Busca um aluno específico pelo ID.
     * 
     * @param id ID do aluno
     * @return Objeto Aluno ou null se não encontrado
     */
    public Aluno buscarPorId(int id) {
        String sql = "SELECT id, nome, idade, nota FROM alunos WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return new Aluno(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getInt("idade"),
                    rs.getDouble("nota")
                );
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao buscar aluno: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Atualiza os dados de um aluno existente.
     * 
     * @param aluno Objeto Aluno com os dados atualizados
     * @return true se atualizado com sucesso, false caso contrário
     */
    public boolean atualizar(Aluno aluno) {
        String sql = "UPDATE alunos SET nome = ?, idade = ?, nota = ? WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, aluno.nome());
            pstmt.setInt(2, aluno.idade());
            pstmt.setDouble(3, aluno.nota());
            pstmt.setInt(4, aluno.id());
            
            int linhasAfetadas = pstmt.executeUpdate();
            return linhasAfetadas > 0;
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao atualizar aluno: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Remove um aluno do banco de dados.
     * 
     * @param id ID do aluno a ser removido
     * @return true se removido com sucesso, false caso contrário
     */
    public boolean deletar(int id) {
        String sql = "DELETE FROM alunos WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            
            int linhasAfetadas = pstmt.executeUpdate();
            return linhasAfetadas > 0;
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao deletar aluno: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Conta o total de alunos cadastrados.
     * 
     * @return Quantidade de alunos
     */
    public int contarTotal() {
        String sql = "SELECT COUNT(*) as total FROM alunos";
        
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                return rs.getInt("total");
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao contar alunos: " + e.getMessage());
        }
        
        return 0;
    }
    
    /**
     * Realiza backup do arquivo de banco de dados.
     * Cria uma cópia com timestamp no nome.
     * 
     * @return true se backup realizado com sucesso, false caso contrário
     */
    public boolean realizarBackup() {
        try {
            // Caminho do arquivo original
            Path origem = Paths.get("gestao_turma.db");
            
            // Verifica se o arquivo existe
            if (!Files.exists(origem)) {
                System.out.println("⚠ Banco de dados não encontrado para backup.");
                return false;
            }
            
            // Cria pasta de backups se não existir
            Path pastaBackup = Paths.get("backups");
            if (!Files.exists(pastaBackup)) {
                Files.createDirectories(pastaBackup);
            }
            
            // Nome do arquivo de backup com timestamp
            String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            Path destino = pastaBackup.resolve("gestao_turma_" + timestamp + ".db");
            
            // Copia o arquivo
            Files.copy(origem, destino, StandardCopyOption.REPLACE_EXISTING);
            
            System.out.println("✓ Backup realizado com sucesso: " + destino);
            return true;
            
        } catch (IOException e) {
            System.err.println("✗ Erro ao realizar backup: " + e.getMessage());
            return false;
        }
    }
}
