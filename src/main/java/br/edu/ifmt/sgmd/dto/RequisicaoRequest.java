package br.edu.ifmt.sgmd.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RequisicaoRequest(
        @NotBlank @Size(max = 80) String turmaDestino,
        @NotBlank @Size(max = 255) String finalidade,
        @Size(max = 500) String observacao,
        @NotEmpty List<@Valid ItemRequisicaoRequest> itens
) {
    public record ItemRequisicaoRequest(
            @NotNull Long materialId,
            @NotNull @Min(1) Integer quantidade
    ) {
    }
}
