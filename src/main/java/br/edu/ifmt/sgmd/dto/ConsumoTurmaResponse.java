package br.edu.ifmt.sgmd.dto;

import java.util.List;

public record ConsumoTurmaResponse(
        List<Linha> itens,
        long totalUnidades
) {
    public record Linha(
            String turma,
            long requisicoes,
            long quantidade
    ) {
    }
}
