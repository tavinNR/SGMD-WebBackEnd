package br.edu.ifmt.sgmd.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioUpdateRequest(
        @NotBlank @Size(max = 120) String nome,
        String cpf,
        @Size(max = 30) String matricula,
        @Size(max = 80) String cargo
) {
}
