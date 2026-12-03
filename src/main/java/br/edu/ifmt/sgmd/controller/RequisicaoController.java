package br.edu.ifmt.sgmd.controller;

import br.edu.ifmt.sgmd.dto.DistribuicaoRequest;
import br.edu.ifmt.sgmd.dto.RejeicaoRequest;
import br.edu.ifmt.sgmd.dto.RequisicaoRequest;
import br.edu.ifmt.sgmd.dto.RequisicaoResponse;
import br.edu.ifmt.sgmd.service.RequisicaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/requisicoes")
public class RequisicaoController {

    private final RequisicaoService requisicaoService;

    public RequisicaoController(RequisicaoService requisicaoService) {
        this.requisicaoService = requisicaoService;
    }

    @GetMapping
    public List<RequisicaoResponse> listar(@RequestParam(required = false) String status) {
        return requisicaoService.listar(status);
    }

    @GetMapping("/{id}")
    public RequisicaoResponse buscar(@PathVariable Long id) {
        return requisicaoService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('REQUISITANTE','ADMIN','GESTOR')")
    public RequisicaoResponse criar(@Valid @RequestBody RequisicaoRequest request) {
        return requisicaoService.criar(request);
    }

    @PostMapping("/{id}/aprovar")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
    public RequisicaoResponse aprovar(@PathVariable Long id) {
        return requisicaoService.aprovar(id);
    }

    @PostMapping("/{id}/rejeitar")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
    public RequisicaoResponse rejeitar(@PathVariable Long id, @Valid @RequestBody RejeicaoRequest request) {
        return requisicaoService.rejeitar(id, request);
    }

    @PostMapping("/{id}/distribuir")
    @PreAuthorize("hasAnyRole('ADMIN','ALMOXARIFE')")
    public RequisicaoResponse distribuir(@PathVariable Long id,
                                         @Valid @RequestBody DistribuicaoRequest request) {
        return requisicaoService.distribuir(id, request);
    }
}
