package br.edu.ifmt.sgmd.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EntradaRequest(
        @NotNull Long materialId,
        @NotNull @Min(1) Integer quantidade,
        @Size(max = 60) String lote,
        @NotBlank @Size(max = 160) String origem,
        @Size(max = 80) String documentoFiscal,
        @Size(max = 500) String observacao
) {
}
