package br.amparo.gestaoturma.service;

import br.amparo.gestaoturma.model.Aluno;

import java.util.List;
import java.util.DoubleSummaryStatistics;

/**
 * Serviço responsável por calcular estatísticas da turma.
 * Utiliza Java Streams para processamento funcional e eficiente dos dados.
 * 
 * @author Professor de Informática
 * @version 1.0
 */
public class EstatisticaService {
    
    /**
     * Calcula a média geral das notas da turma.
     * 
     * @param alunos Lista de alunos
     * @return Média das notas ou 0.0 se lista vazia
     */
    public double calcularMedia(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return 0.0;
        }
        
        return alunos.stream()
                .mapToDouble(Aluno::nota)
                .average()
                .orElse(0.0);
    }
    
    /**
     * Encontra a maior nota da turma.
     * 
     * @param alunos Lista de alunos
     * @return Maior nota ou 0.0 se lista vazia
     */
    public double encontrarMaiorNota(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return 0.0;
        }
        
        return alunos.stream()
                .mapToDouble(Aluno::nota)
                .max()
                .orElse(0.0);
    }
    
    /**
     * Encontra a menor nota da turma.
     * 
     * @param alunos Lista de alunos
     * @return Menor nota ou 0.0 se lista vazia
     */
    public double encontrarMenorNota(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return 0.0;
        }
        
        return alunos.stream()
                .mapToDouble(Aluno::nota)
                .min()
                .orElse(0.0);
    }
    
    /**
     * Conta quantos alunos estão aprovados (nota >= 6.0).
     * 
     * @param alunos Lista de alunos
     * @return Quantidade de aprovados
     */
    public long contarAprovados(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return 0;
        }
        
        return alunos.stream()
                .filter(Aluno::isAprovado)
                .count();
    }
    
    /**
     * Conta quantos alunos estão reprovados (nota < 6.0).
     * 
     * @param alunos Lista de alunos
     * @return Quantidade de reprovados
     */
    public long contarReprovados(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return 0;
        }
        
        return alunos.stream()
                .filter(aluno -> !aluno.isAprovado())
                .count();
    }
    
    /**
     * Retorna o total de alunos na lista.
     * 
     * @param alunos Lista de alunos
     * @return Quantidade total de alunos
     */
    public int contarTotal(List<Aluno> alunos) {
        return alunos != null ? alunos.size() : 0;
    }
    
    /**
     * Calcula todas as estatísticas de uma vez usando DoubleSummaryStatistics.
     * Mais eficiente quando precisa de múltiplas estatísticas.
     * 
     * @param alunos Lista de alunos
     * @return Objeto com estatísticas resumidas
     */
    public DoubleSummaryStatistics calcularEstatisticasCompletas(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return new DoubleSummaryStatistics();
        }
        
        return alunos.stream()
                .mapToDouble(Aluno::nota)
                .summaryStatistics();
    }
    
    /**
     * Gera um relatório textual com todas as estatísticas.
     * 
     * @param alunos Lista de alunos
     * @return String formatada com o relatório
     */
    public String gerarRelatorioEstatisticas(List<Aluno> alunos) {
        if (alunos == null || alunos.isEmpty()) {
            return "Nenhum aluno cadastrado.";
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════\n");
        sb.append("       ESTATÍSTICAS DA TURMA\n");
        sb.append("═══════════════════════════════════════\n\n");
        
        sb.append(String.format("Total de Alunos: %d\n", contarTotal(alunos)));
        sb.append(String.format("Média Geral: %.2f\n", calcularMedia(alunos)));
        sb.append(String.format("Maior Nota: %.2f\n", encontrarMaiorNota(alunos)));
        sb.append(String.format("Menor Nota: %.2f\n", encontrarMenorNota(alunos)));
        sb.append("\n");
        sb.append(String.format("Aprovados (nota ≥ 6.0): %d\n", contarAprovados(alunos)));
        sb.append(String.format("Reprovados (nota < 6.0): %d\n", contarReprovados(alunos)));
        
        // Calcula percentuais
        double percentualAprovacao = (contarAprovados(alunos) * 100.0) / contarTotal(alunos);
        sb.append(String.format("\nPercentual de Aprovação: %.1f%%\n", percentualAprovacao));
        
        sb.append("═══════════════════════════════════════\n");
        
        return sb.toString();
    }
    
    /**
     * Exporta a lista de alunos para formato TXT.
     * 
     * @param alunos Lista de alunos
     * @return Conteúdo formatado para arquivo TXT
     */
    public String exportarParaTXT(List<Aluno> alunos) {
        StringBuilder sb = new StringBuilder();
        sb.append("═══════════════════════════════════════════════════════\n");
        sb.append("         RELATÓRIO DE ALUNOS - GESTÃO DE TURMA\n");
        sb.append("═══════════════════════════════════════════════════════\n\n");
        
        if (alunos == null || alunos.isEmpty()) {
            sb.append("Nenhum aluno cadastrado.\n");
        } else {
            sb.append(String.format("%-5s %-30s %-6s %-6s %-12s\n", 
                    "ID", "NOME", "IDADE", "NOTA", "STATUS"));
            sb.append("─────────────────────────────────────────────────────\n");
            
            for (Aluno aluno : alunos) {
                sb.append(String.format("%-5d %-30s %-6d %-6.2f %-12s\n",
                        aluno.id(),
                        aluno.nome(),
                        aluno.idade(),
                        aluno.nota(),
                        aluno.getStatus()));
            }
            
            sb.append("\n");
            sb.append(gerarRelatorioEstatisticas(alunos));
        }
        
        return sb.toString();
    }
    
    /**
     * Exporta a lista de alunos para formato CSV.
     * 
     * @param alunos Lista de alunos
     * @return Conteúdo formatado para arquivo CSV
     */
    public String exportarParaCSV(List<Aluno> alunos) {
        StringBuilder sb = new StringBuilder();
        
        // Cabeçalho CSV
        sb.append("ID;Nome;Idade;Nota;Status\n");
        
        if (alunos != null && !alunos.isEmpty()) {
            for (Aluno aluno : alunos) {
                sb.append(String.format("%d;%s;%d;%.2f;%s\n",
                        aluno.id(),
                        aluno.nome(),
                        aluno.idade(),
                        aluno.nota(),
                        aluno.getStatus()));
            }
        }
        
        return sb.toString();
    }
}
