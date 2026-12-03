package br.edu.ifmt.sgmd.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record DistribuicaoRequest(
        @NotBlank @Size(max = 120) String recebedorNome,
        @NotBlank @Size(max = 20) String recebedorDocumento,
        @Size(max = 255) String observacao,
        List<@Valid EntregaItem> itens
) {
    public record EntregaItem(
            @NotNull Long itemId,
            @NotNull @Min(0) Integer quantidade
    ) {
    }
}
