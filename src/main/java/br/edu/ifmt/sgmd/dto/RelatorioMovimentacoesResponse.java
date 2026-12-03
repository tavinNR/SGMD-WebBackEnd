package br.edu.ifmt.sgmd.dto;

import java.time.LocalDate;
import java.util.List;

public record RelatorioMovimentacoesResponse(
        LocalDate inicio,
        LocalDate fim,
        long totalEntradas,
        long totalSaidas,
        long totalPerdas,
        List<Linha> itens
) {
    public record Linha(
            Long materialId,
            String codigo,
            String nome,
            String categoria,
            String unidadeMedida,
            long entradas,
            long saidas,
            long perdas,
            int saldoAtual
    ) {
    }
}
