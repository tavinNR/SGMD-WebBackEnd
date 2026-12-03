package br.edu.ifmt.sgmd.dto;

public record MaterialResponse(
        Long id,
        String codigo,
        String nome,
        String descricao,
        Long categoriaId,
        String categoria,
        String unidadeMedida,
        Integer estoqueMinimo,
        Integer quantidadeAtual,
        String localArmazenamento,
        String situacao,
        boolean ativo
) {
}
