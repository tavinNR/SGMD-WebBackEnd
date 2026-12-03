package br.edu.ifmt.sgmd.controller;

import br.edu.ifmt.sgmd.dto.MaterialRequest;
import br.edu.ifmt.sgmd.dto.MaterialResponse;
import br.edu.ifmt.sgmd.service.MaterialService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/materiais")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping
    public List<MaterialResponse> listar(@RequestParam(required = false) String q,
                                         @RequestParam(required = false) Long categoriaId,
                                         @RequestParam(required = false) String situacao) {
        return materialService.listar(q, categoriaId, situacao);
    }

    @GetMapping("/{id}")
    public MaterialResponse buscar(@PathVariable Long id) {
        return materialService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public MaterialResponse criar(@Valid @RequestBody MaterialRequest request) {
        return materialService.criar(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public MaterialResponse atualizar(@PathVariable Long id, @Valid @RequestBody MaterialRequest request) {
        return materialService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR')")
    public void desativar(@PathVariable Long id) {
        materialService.desativar(id);
    }
}
