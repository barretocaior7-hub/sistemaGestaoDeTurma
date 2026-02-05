package br.amparo.gestaoturma.model;

/**
 * Enum que representa os tipos de usuários do sistema.
 * 
 * @author Professor de Informática
 * @version 2.0
 */
public enum TipoUsuario {
    ALUNO("Aluno"),
    PROFESSOR("Professor"),
    COORDENADOR("Coordenador");
    
    private final String descricao;
    
    TipoUsuario(String descricao) {
        this.descricao = descricao;
    }
    
    public String getDescricao() {
        return descricao;
    }
    
    @Override
    public String toString() {
        return descricao;
    }
}
