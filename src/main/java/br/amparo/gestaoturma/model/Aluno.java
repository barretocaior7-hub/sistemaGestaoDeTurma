package br.amparo.gestaoturma.model;

/**
 * Record que representa um Aluno no sistema.
 * Utilizando Java Records (Java 14+) para imutabilidade e simplicidade.
 * 
 * @param id Identificador único do aluno (auto-incremento no banco)
 * @param nome Nome completo do aluno
 * @param idade Idade do aluno em anos
 * @param nota Nota do aluno (de 0.0 a 10.0)
 * 
 * @author Professor de Informática
 * @version 1.0
 */
public record Aluno(
    Integer id,
    String nome,
    int idade,
    double nota
) {
    
    /**
     * Construtor compacto com validações.
     * Garante que os dados estejam corretos antes de criar a instância.
     */
    public Aluno {
        // Validação do nome
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome não pode ser vazio");
        }
        
        // Validação da idade
        if (idade < 0 || idade > 150) {
            throw new IllegalArgumentException("Idade inválida");
        }
        
        // Validação da nota
        if (nota < 0.0 || nota > 10.0) {
            throw new IllegalArgumentException("Nota deve estar entre 0 e 10");
        }
    }
    
    /**
     * Construtor alternativo para criação de novo aluno (sem ID).
     * Útil ao cadastrar um aluno que ainda não está no banco.
     */
    public Aluno(String nome, int idade, double nota) {
        this(null, nome, idade, nota);
    }
    
    /**
     * Verifica se o aluno está aprovado.
     * Critério: nota >= 6.0
     * 
     * @return true se aprovado, false se reprovado
     */
    public boolean isAprovado() {
        return nota >= 6.0;
    }
    
    /**
     * Retorna o status do aluno (Aprovado/Reprovado).
     * 
     * @return String com o status
     */
    public String getStatus() {
        return isAprovado() ? "Aprovado" : "Reprovado";
    }
    
    /**
     * Formata a nota com duas casas decimais.
     * 
     * @return Nota formatada como String
     */
    public String getNotaFormatada() {
        return String.format("%.2f", nota);
    }
}
