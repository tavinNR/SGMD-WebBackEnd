package br.edu.ifmt.sgmd.dto;

import br.edu.ifmt.sgmd.domain.StatusRequisicao;

import java.time.LocalDateTime;
import java.util.List;

public record RequisicaoResponse(
        Long id,
        String protocolo,
        Long solicitanteId,
        String solicitante,
        String turmaDestino,
        String finalidade,
        String observacao,
        StatusRequisicao status,
        LocalDateTime criadoEm,
        LocalDateTime analisadoEm,
        String analisadoPor,
        String motivoRejeicao,
        List<ItemResponse> itens,
        DistribuicaoResponse distribuicao,
        int totalUnidades
) {
    public record ItemResponse(
            Long id,
            Long materialId,
            String codigo,
            String nome,
            String unidadeMedida,
            Integer quantidadeSolicitada,
            Integer quantidadeEntregue
    ) {
    }

    public record DistribuicaoResponse(
            Long id,
            String recebedorNome,
            String recebedorDocumento,
            String entreguePor,
            LocalDateTime dataHora,
            String observacao
    ) {
    }
}
