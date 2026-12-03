package br.edu.ifmt.sgmd.dto;

import br.edu.ifmt.sgmd.domain.TipoMovimentacao;

import java.time.LocalDateTime;

public record MovimentacaoResponse(
        Long id,
        TipoMovimentacao tipo,
        Long materialId,
        String materialCodigo,
        String materialNome,
        String unidadeMedida,
        Integer quantidade,
        Integer saldoAnterior,
        Integer saldoPosterior,
        String lote,
        String origem,
        String documentoFiscal,
        String observacao,
        LocalDateTime dataHora,
        String usuario,
        String protocolo
) {
}
