package br.edu.ifmt.sgmd.controller;

import br.edu.ifmt.sgmd.dto.UsuarioCreateRequest;
import br.edu.ifmt.sgmd.dto.UsuarioResponse;
import br.edu.ifmt.sgmd.dto.UsuarioUpdateRequest;
import br.edu.ifmt.sgmd.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/me")
    public UsuarioResponse me() {
        return usuarioService.atual();
    }

    @PutMapping("/me")
    public UsuarioResponse atualizarMeuPerfil(@Valid @RequestBody UsuarioUpdateRequest request) {
        return usuarioService.atualizarProprioPerfil(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/requisitantes")
    public List<UsuarioResponse> listarRequisitantes() {
        return usuarioService.listarRequisitantes();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse criar(@Valid @RequestBody UsuarioCreateRequest request) {
        return usuarioService.criar(request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse alterarStatus(@PathVariable Long id, @RequestParam boolean ativo) {
        return usuarioService.alterarStatus(id, ativo);
    }
}
