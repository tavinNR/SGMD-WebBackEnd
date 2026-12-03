package br.edu.ifmt.sgmd.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MaterialRequest(
        @NotBlank @Size(max = 30) String codigo,
        @NotBlank @Size(max = 120) String nome,
        @Size(max = 500) String descricao,
        @NotNull Long categoriaId,
        @NotBlank @Size(max = 30) String unidadeMedida,
        @NotNull @Min(0) Integer estoqueMinimo,
        @Size(max = 120) String localArmazenamento
) {
}
