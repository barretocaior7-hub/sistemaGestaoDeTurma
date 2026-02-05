package br.amparo.gestaoturma.dao;

import br.amparo.gestaoturma.model.TipoUsuario;
import br.amparo.gestaoturma.model.Usuario;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO para gerenciar usuários do sistema.
 * 
 * @author Professor de Informática
 * @version 2.0
 */
public class UsuarioDAO {
    
    private static final String DB_URL = "jdbc:sqlite:gestao_turma.db";
    
    public UsuarioDAO() {
        inicializarTabela();
        criarUsuarioPadrao();
    }
    
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }
    
    /**
     * Cria a tabela de usuários se não existir.
     */
    private void inicializarTabela() {
        String sql = """
            CREATE TABLE IF NOT EXISTS usuarios (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL,
                cpf TEXT UNIQUE NOT NULL,
                email TEXT UNIQUE NOT NULL,
                senha TEXT NOT NULL,
                tipo_usuario TEXT NOT NULL CHECK(tipo_usuario IN ('ALUNO', 'PROFESSOR', 'COORDENADOR')),
                ativo INTEGER DEFAULT 1,
                data_cadastro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
            """;
        
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            System.out.println("✓ Tabela de usuários inicializada!");
        } catch (SQLException e) {
            System.err.println("✗ Erro ao criar tabela de usuários: " + e.getMessage());
        }
    }
    
    /**
     * Cria usuários padrão para teste (se não existirem).
     */
    private void criarUsuarioPadrao() {
        // Verifica se já existe algum coordenador
        if (contarPorTipo(TipoUsuario.COORDENADOR) == 0) {
            Usuario coordenador = new Usuario(
                "Admin Coordenador",
                "000.000.000-00",
                "admin@escola.com",
                "admin123",
                TipoUsuario.COORDENADOR
            );
            inserir(coordenador);
            System.out.println("✓ Usuário coordenador padrão criado!");
            System.out.println("  Login: admin@escola.com");
            System.out.println("  Senha: admin123");
        }
        
        // Cria professor padrão
        if (contarPorTipo(TipoUsuario.PROFESSOR) == 0) {
            Usuario professor = new Usuario(
                "Professor Teste",
                "111.111.111-11",
                "professor@escola.com",
                "prof123",
                TipoUsuario.PROFESSOR
            );
            inserir(professor);
            System.out.println("✓ Usuário professor padrão criado!");
            System.out.println("  Login: professor@escola.com");
            System.out.println("  Senha: prof123");
        }
        
        // Cria aluno padrão
        if (contarPorTipo(TipoUsuario.ALUNO) == 0) {
            Usuario aluno = new Usuario(
                "Aluno Teste",
                "222.222.222-22",
                "aluno@escola.com",
                "aluno123",
                TipoUsuario.ALUNO
            );
            inserir(aluno);
            System.out.println("✓ Usuário aluno padrão criado!");
            System.out.println("  Login: aluno@escola.com");
            System.out.println("  Senha: aluno123");
        }
    }
    
    /**
     * Insere um novo usuário.
     */
    public boolean inserir(Usuario usuario) {
        String sql = "INSERT INTO usuarios (nome, cpf, email, senha, tipo_usuario, ativo) VALUES (?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, usuario.nome());
            pstmt.setString(2, usuario.cpf());
            pstmt.setString(3, usuario.email());
            pstmt.setString(4, usuario.senha());
            pstmt.setString(5, usuario.tipoUsuario().name());
            pstmt.setInt(6, usuario.ativo() ? 1 : 0);
            
            return pstmt.executeUpdate() > 0;
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir usuário: " + e.getMessage());
            return false;
        }
    }

    /**
     * Insere um novo usuário e retorna o id gerado (ou -1 em falha).
     */
    public int inserirRetornandoId(Usuario usuario) {
        String sql = "INSERT INTO usuarios (nome, cpf, email, senha, tipo_usuario, ativo) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, usuario.nome());
            pstmt.setString(2, usuario.cpf());
            pstmt.setString(3, usuario.email());
            pstmt.setString(4, usuario.senha());
            pstmt.setString(5, usuario.tipoUsuario().name());
            pstmt.setInt(6, usuario.ativo() ? 1 : 0);

            int affected = pstmt.executeUpdate();
            if (affected == 0) return -1;
            try (ResultSet keys = pstmt.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
            // fallback para SQLite: usar last_insert_rowid() se getGeneratedKeys não retornou o id
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery("SELECT last_insert_rowid()")) {
                if (rs.next()) return rs.getInt(1);
            } catch (SQLException ex) {
                System.err.println("✗ Erro ao recuperar last_insert_rowid: " + ex.getMessage());
            }
            // último recurso: procurar pelo email (único) para recuperar o id — útil quando getGeneratedKeys falha
            try (PreparedStatement ps2 = conn.prepareStatement("SELECT id FROM usuarios WHERE email = ? ORDER BY id DESC LIMIT 1")) {
                ps2.setString(1, usuario.email());
                try (ResultSet rs2 = ps2.executeQuery()) {
                    if (rs2.next()) return rs2.getInt(1);
                }
            } catch (SQLException ex) {
                System.err.println("✗ Erro ao recuperar id por email como fallback: " + ex.getMessage());
            }
            return -1;
        } catch (SQLException e) {
            System.err.println("✗ Erro ao inserir usuário (retornando id): " + e.getMessage());
            return -1;
        }
    }
    
    /**
     * Autentica um usuário (login).
     */
    public Usuario autenticar(String email, String senha) {
        String sql = "SELECT * FROM usuarios WHERE email = ? AND senha = ? AND ativo = 1";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, email);
            pstmt.setString(2, senha);
            
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return new Usuario(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getString("cpf"),
                    rs.getString("email"),
                    rs.getString("senha"),
                    TipoUsuario.valueOf(rs.getString("tipo_usuario")),
                    rs.getInt("ativo") == 1
                );
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao autenticar: " + e.getMessage());
        }
        
        return null;
    }
    
    /**
     * Lista todos os usuários.
     */
    public List<Usuario> listarTodos() {
        List<Usuario> usuarios = new ArrayList<>();
        String sql = "SELECT * FROM usuarios ORDER BY nome";
        
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Usuario usuario = new Usuario(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getString("cpf"),
                    rs.getString("email"),
                    rs.getString("senha"),
                    TipoUsuario.valueOf(rs.getString("tipo_usuario")),
                    rs.getInt("ativo") == 1
                );
                usuarios.add(usuario);
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar usuários: " + e.getMessage());
        }
        
        return usuarios;
    }
    
    /**
     * Lista usuários por tipo.
     */
    public List<Usuario> listarPorTipo(TipoUsuario tipo) {
        List<Usuario> usuarios = new ArrayList<>();
        String sql = "SELECT * FROM usuarios WHERE tipo_usuario = ? ORDER BY nome";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, tipo.name());
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                Usuario usuario = new Usuario(
                    rs.getInt("id"),
                    rs.getString("nome"),
                    rs.getString("cpf"),
                    rs.getString("email"),
                    rs.getString("senha"),
                    TipoUsuario.valueOf(rs.getString("tipo_usuario")),
                    rs.getInt("ativo") == 1
                );
                usuarios.add(usuario);
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao listar por tipo: " + e.getMessage());
        }
        
        return usuarios;
    }
    
    /**
     * Conta usuários por tipo.
     */
    public int contarPorTipo(TipoUsuario tipo) {
        String sql = "SELECT COUNT(*) as total FROM usuarios WHERE tipo_usuario = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, tipo.name());
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("total");
            }
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao contar: " + e.getMessage());
        }
        
        return 0;
    }
    
    /**
     * Atualiza um usuário.
     */
    public boolean atualizar(Usuario usuario) {
        String sql = "UPDATE usuarios SET nome = ?, cpf = ?, email = ?, senha = ?, tipo_usuario = ?, ativo = ? WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, usuario.nome());
            pstmt.setString(2, usuario.cpf());
            pstmt.setString(3, usuario.email());
            pstmt.setString(4, usuario.senha());
            pstmt.setString(5, usuario.tipoUsuario().name());
            pstmt.setInt(6, usuario.ativo() ? 1 : 0);
            pstmt.setInt(7, usuario.id());
            
            return pstmt.executeUpdate() > 0;
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao atualizar: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Deleta um usuário.
     */
    public boolean deletar(int id) {
        String sql = "DELETE FROM usuarios WHERE id = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
            
        } catch (SQLException e) {
            System.err.println("✗ Erro ao deletar: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Verifica se email já existe.
     */
    public boolean emailExiste(String email) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE email = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();
            
            return rs.next() && rs.getInt(1) > 0;
            
        } catch (SQLException e) {
            return false;
        }
    }
    
    /**
     * Verifica se CPF já existe.
     */
    public boolean cpfExiste(String cpf) {
        String sql = "SELECT COUNT(*) FROM usuarios WHERE cpf = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, cpf);
            ResultSet rs = pstmt.executeQuery();
            
            return rs.next() && rs.getInt(1) > 0;
            
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Recupera o id do usuário pelo email.
     */
    public int buscarIdPorEmail(String email) {
        String sql = "SELECT id FROM usuarios WHERE email = ? ORDER BY id DESC LIMIT 1";
        try (Connection conn = getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt("id");
            }
        } catch (SQLException e) {
            System.err.println("✗ Erro ao buscar id por email: " + e.getMessage());
        }
        return -1;
    }
}
