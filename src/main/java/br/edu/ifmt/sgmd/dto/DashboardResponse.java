package br.edu.ifmt.sgmd.dto;

import java.util.List;

public record DashboardResponse(
        Indicadores indicadores,
        List<MaterialResponse> alertas,
        List<RequisicaoResponse> recentes,
        List<MovimentacaoResponse> movimentacoesRecentes
) {
    public record Indicadores(
            long totalMateriais,
            long totalUnidades,
            long itensEmFalta,
            long itensAbaixoMinimo,
            long requisicoesPendentes,
            long requisicoesAprovadas,
            long requisicoesEntregues
    ) {
    }
}
