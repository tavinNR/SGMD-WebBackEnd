package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Auditoria;
import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.dto.AuditoriaResponse;
import br.edu.ifmt.sgmd.repository.AuditoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioLogadoService usuarioLogadoService;
    private final MapperService mapper;

    public AuditoriaService(AuditoriaRepository auditoriaRepository,
                            UsuarioLogadoService usuarioLogadoService,
                            MapperService mapper) {
        this.auditoriaRepository = auditoriaRepository;
        this.usuarioLogadoService = usuarioLogadoService;
        this.mapper = mapper;
    }

    public void registrar(String operacao, String entidade, Long entidadeId, String detalhes) {
        Auditoria auditoria = new Auditoria();
        auditoria.setUsuario(usuarioLogadoService.atualOuNull());
        auditoria.setOperacao(operacao);
        auditoria.setEntidade(entidade);
        auditoria.setEntidadeId(entidadeId);
        auditoria.setDetalhes(detalhes != null && detalhes.length() > 1000
                ? detalhes.substring(0, 1000) : detalhes);
        auditoriaRepository.save(auditoria);
    }

    @Transactional(readOnly = true)
    public List<AuditoriaResponse> listar() {
        return auditoriaRepository.findTop200ByOrderByDataHoraDesc().stream()
                .map(mapper::auditoria)
                .toList();
    }
}
