package br.amparo.gestaoturma.model;

/**
 * Record que representa uma Disciplina.
 *
 * @param id Identificador
 * @param nome Nome da disciplina
 * @param descricao Descrição opcional
 */
public record Disciplina(
    Integer id,
    String nome,
    String descricao
) {
    public Disciplina {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome da disciplina não pode ser vazio");
        }
    }

    public Disciplina(String nome, String descricao) {
        this(null, nome, descricao);
    }

    public Disciplina(String nome) {
        this(null, nome, "");
    }
}
