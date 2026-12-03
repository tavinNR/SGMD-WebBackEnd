package br.edu.ifmt.sgmd.dto;

import br.edu.ifmt.sgmd.domain.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioCreateRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 6, max = 72) String senha,
        String cpf,
        @Size(max = 30) String matricula,
        @Size(max = 80) String cargo,
        @NotNull Perfil perfil
) {
}
