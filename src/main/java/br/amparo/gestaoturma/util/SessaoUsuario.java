package br.amparo.gestaoturma.util;

import br.amparo.gestaoturma.model.Usuario;

/**
 * Classe Singleton para gerenciar a sessão do usuário logado.
 * 
 * @author Professor de Informática
 * @version 2.0
 */
public class SessaoUsuario {
    
    private static SessaoUsuario instancia;
    private Usuario usuarioLogado;
    
    private SessaoUsuario() {
    }
    
    /**
     * Retorna a instância única da sessão.
     */
    public static SessaoUsuario getInstancia() {
        if (instancia == null) {
            instancia = new SessaoUsuario();
        }
        return instancia;
    }
    
    /**
     * Define o usuário logado.
     */
    public void setUsuarioLogado(Usuario usuario) {
        this.usuarioLogado = usuario;
    }
    
    /**
     * Retorna o usuário logado.
     */
    public Usuario getUsuarioLogado() {
        return usuarioLogado;
    }
    
    /**
     * Verifica se existe um usuário logado.
     */
    public boolean isLogado() {
        return usuarioLogado != null;
    }
    
    /**
     * Faz logout (limpa a sessão).
     */
    public void logout() {
        usuarioLogado = null;
    }
    
    /**
     * Verifica se o usuário logado é Aluno.
     */
    public boolean isAluno() {
        return isLogado() && usuarioLogado.isAluno();
    }
    
    /**
     * Verifica se o usuário logado é Professor.
     */
    public boolean isProfessor() {
        return isLogado() && usuarioLogado.isProfessor();
    }
    
    /**
     * Verifica se o usuário logado é Coordenador.
     */
    public boolean isCoordenador() {
        return isLogado() && usuarioLogado.isCoordenador();
    }
}
