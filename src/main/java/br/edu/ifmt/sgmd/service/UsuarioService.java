package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Perfil;
import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.dto.UsuarioCreateRequest;
import br.edu.ifmt.sgmd.dto.UsuarioResponse;
import br.edu.ifmt.sgmd.dto.UsuarioUpdateRequest;
import br.edu.ifmt.sgmd.exception.ApiException;
import br.edu.ifmt.sgmd.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioLogadoService usuarioLogadoService;
    private final AuditoriaService auditoriaService;
    private final MapperService mapper;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          PasswordEncoder passwordEncoder,
                          UsuarioLogadoService usuarioLogadoService,
                          AuditoriaService auditoriaService,
                          MapperService mapper) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioLogadoService = usuarioLogadoService;
        this.auditoriaService = auditoriaService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse atual() {
        return mapper.usuario(usuarioLogadoService.atual(), false);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByNomeAsc().stream()
                .map(usuario -> mapper.usuario(usuario, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarRequisitantes() {
        return usuarioRepository.findByPerfilAndAtivoTrueOrderByNomeAsc(Perfil.REQUISITANTE).stream()
                .map(usuario -> mapper.usuario(usuario, true))
                .toList();
    }

    @Transactional
    public UsuarioResponse criar(UsuarioCreateRequest request) {
        String email = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.regra("Já existe um usuário com este e-mail.");
        }

        String cpf = usuarioLogadoService.cpfNormalizado(request.cpf());
        if (cpf != null && usuarioRepository.existsByCpf(cpf)) {
            throw ApiException.regra("Já existe um usuário com este CPF.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setCpf(cpf);
        usuario.setMatricula(limpar(request.matricula()));
        usuario.setCargo(limpar(request.cargo()));
        usuario.setPerfil(request.perfil());
        usuario.setAtivo(true);
        usuarioRepository.save(usuario);

        auditoriaService.registrar("CRIACAO", "Usuario", usuario.getId(),
                "Usuário criado com perfil " + usuario.getPerfil());
        return mapper.usuario(usuario, false);
    }

    @Transactional
    public UsuarioResponse atualizarProprioPerfil(UsuarioUpdateRequest request) {
        Usuario usuario = usuarioLogadoService.atual();
        String cpf = usuarioLogadoService.cpfNormalizado(request.cpf());

        if (cpf != null && !cpf.equals(usuario.getCpf()) && usuarioRepository.existsByCpf(cpf)) {
            throw ApiException.regra("Já existe um usuário com este CPF.");
        }

        usuario.setNome(request.nome().trim());
        usuario.setCpf(cpf);
        usuario.setMatricula(limpar(request.matricula()));
        usuario.setCargo(limpar(request.cargo()));
        usuarioRepository.save(usuario);

        auditoriaService.registrar("EDICAO", "Usuario", usuario.getId(), "Atualização do próprio perfil");
        return mapper.usuario(usuario, false);
    }

    @Transactional
    public UsuarioResponse alterarStatus(Long id, boolean ativo) {
        Usuario usuario = buscarEntidade(id);
        if (!ativo && usuario.getId().equals(usuarioLogadoService.atual().getId())) {
            throw ApiException.regra("Não é possível desativar o próprio usuário.");
        }
        usuario.setAtivo(ativo);
        usuarioRepository.save(usuario);
        auditoriaService.registrar(ativo ? "ATIVACAO" : "DESATIVACAO", "Usuario", id,
                "Status alterado para " + (ativo ? "ativo" : "inativo"));
        return mapper.usuario(usuario, true);
    }

    @Transactional(readOnly = true)
    public Usuario buscarEntidade(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Usuário não encontrado."));
    }

    private String limpar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
