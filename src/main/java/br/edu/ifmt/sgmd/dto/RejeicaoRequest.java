package br.edu.ifmt.sgmd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejeicaoRequest(
        @NotBlank @Size(max = 255) String motivo
) {
}
