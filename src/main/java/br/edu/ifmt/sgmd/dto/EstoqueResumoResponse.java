package br.edu.ifmt.sgmd.dto;

import java.util.List;

public record EstoqueResumoResponse(
        List<MaterialResponse> materiais,
        long totalUnidades,
        long itensEmFalta,
        long itensAbaixoMinimo,
        long unidadesARepor
) {
}
