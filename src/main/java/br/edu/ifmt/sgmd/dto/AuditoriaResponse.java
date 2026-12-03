package br.edu.ifmt.sgmd.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AuditoriaResponse(
        Long id,
        String usuario,
        String operacao,
        String entidade,
        Long entidadeId,
        String detalhes,
        LocalDateTime dataHora
) {
}
