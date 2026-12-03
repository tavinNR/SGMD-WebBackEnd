package br.edu.ifmt.sgmd.controller;

import br.edu.ifmt.sgmd.dto.EntradaRequest;
import br.edu.ifmt.sgmd.dto.EstoqueResumoResponse;
import br.edu.ifmt.sgmd.dto.MovimentacaoResponse;
import br.edu.ifmt.sgmd.dto.SaidaRequest;
import br.edu.ifmt.sgmd.service.EstoqueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/estoque")
public class EstoqueController {

    private final EstoqueService estoqueService;

    public EstoqueController(EstoqueService estoqueService) {
        this.estoqueService = estoqueService;
    }

    @GetMapping
    public EstoqueResumoResponse resumo(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) Long categoriaId,
                                        @RequestParam(required = false) String situacao) {
        return estoqueService.resumo(q, categoriaId, situacao);
    }

    @GetMapping("/movimentacoes")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public List<MovimentacaoResponse> movimentacoes() {
        return estoqueService.movimentacoesRecentes();
    }

    @PostMapping("/entradas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ALMOXARIFE')")
    public MovimentacaoResponse entrada(@Valid @RequestBody EntradaRequest request) {
        return estoqueService.registrarEntrada(request);
    }

    @PostMapping("/saidas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ALMOXARIFE')")
    public MovimentacaoResponse saida(@Valid @RequestBody SaidaRequest request) {
        return estoqueService.registrarSaida(request);
    }

    @PostMapping("/perdas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','ALMOXARIFE')")
    public MovimentacaoResponse perda(@Valid @RequestBody SaidaRequest request) {
        return estoqueService.registrarPerda(request);
    }
}
