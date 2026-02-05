package br.amparo.gestaoturma.model;

/**
 * Record que representa uma Turma.
 *
 * @param id Identificador
 * @param nome Nome da turma
 * @param descricao Descrição opcional
 */
public record Turma(
    Integer id,
    String nome,
    String descricao
) {
    public Turma {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome da turma não pode ser vazio");
        }
    }

    public Turma(String nome, String descricao) {
        this(null, nome, descricao);
    }
}
