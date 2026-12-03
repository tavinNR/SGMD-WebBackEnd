package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.exception.ApiException;
import br.edu.ifmt.sgmd.repository.UsuarioRepository;
import br.edu.ifmt.sgmd.util.DocumentoUtils;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioLogadoService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioLogadoService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public Usuario atual() {
        Usuario usuario = atualOuNull();
        if (usuario == null) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Sessão expirada. Faça login novamente.");
        }
        return usuario;
    }

    @Transactional(readOnly = true)
    public Usuario atualOuNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return usuarioRepository.findByEmailIgnoreCase(authentication.getName()).orElse(null);
    }

    public String cpfNormalizado(String cpf) {
        String digitos = DocumentoUtils.somenteDigitos(cpf);
        if (digitos != null && !digitos.isBlank() && digitos.length() != 11) {
            throw ApiException.invalido("CPF deve conter 11 dígitos.");
        }
        return digitos == null || digitos.isBlank() ? null : digitos;
    }
}
