package br.edu.ifmt.sgmd.dto;

import br.edu.ifmt.sgmd.domain.Perfil;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String cpf,
        String matricula,
        String cargo,
        Perfil perfil,
        String escola,
        boolean ativo
) {
}
