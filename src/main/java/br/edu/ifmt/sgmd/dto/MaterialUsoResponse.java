package br.edu.ifmt.sgmd.dto;

import java.util.List;

public record MaterialUsoResponse(
        List<Linha> itens
) {
    public record Linha(
            Long materialId,
            String codigo,
            String nome,
            String unidadeMedida,
            long quantidade
    ) {
    }
}
