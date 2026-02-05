package br.amparo.gestaoturma.model;

/**
 * Record que representa um Usuário do sistema.
 * 
 * @param id Identificador único
 * @param nome Nome completo
 * @param cpf CPF único
 * @param email Email único
 * @param senha Senha (hash)
 * @param tipoUsuario Tipo de usuário (ALUNO, PROFESSOR, COORDENADOR)
 * @param ativo Status do usuário
 * 
 * @author Professor de Informática
 * @version 2.0
 */
public record Usuario(
    Integer id,
    String nome,
    String cpf,
    String email,
    String senha,
    TipoUsuario tipoUsuario,
    boolean ativo
) {
    
    /**
     * Construtor compacto com validações.
     */
    public Usuario {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome não pode ser vazio");
        }
        
        if (cpf == null || cpf.isBlank()) {
            throw new IllegalArgumentException("CPF não pode ser vazio");
        }
        
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Email inválido");
        }
        
        if (senha == null || senha.length() < 4) {
            throw new IllegalArgumentException("Senha deve ter no mínimo 4 caracteres");
        }
        
        if (tipoUsuario == null) {
            throw new IllegalArgumentException("Tipo de usuário é obrigatório");
        }
    }
    
    /**
     * Construtor para novo usuário (sem ID).
     */
    public Usuario(String nome, String cpf, String email, String senha, TipoUsuario tipoUsuario) {
        this(null, nome, cpf, email, senha, tipoUsuario, true);
    }
    
    /**
     * Verifica se o usuário é Aluno.
     */
    public boolean isAluno() {
        return tipoUsuario == TipoUsuario.ALUNO;
    }
    
    /**
     * Verifica se o usuário é Professor.
     */
    public boolean isProfessor() {
        return tipoUsuario == TipoUsuario.PROFESSOR;
    }
    
    /**
     * Verifica se o usuário é Coordenador.
     */
    public boolean isCoordenador() {
        return tipoUsuario == TipoUsuario.COORDENADOR;
    }
}
