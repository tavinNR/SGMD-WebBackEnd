package br.edu.ifmt.sgmd.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaidaRequest(
        @NotNull Long materialId,
        @NotNull @Min(1) Integer quantidade,
        @NotBlank @Size(max = 255) String motivo,
        @Size(max = 500) String observacao
) {
}
