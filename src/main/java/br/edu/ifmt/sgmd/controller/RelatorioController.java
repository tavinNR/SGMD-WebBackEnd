package br.edu.ifmt.sgmd.controller;

import br.edu.ifmt.sgmd.dto.ConsumoTurmaResponse;
import br.edu.ifmt.sgmd.dto.DashboardResponse;
import br.edu.ifmt.sgmd.dto.MaterialResponse;
import br.edu.ifmt.sgmd.dto.MaterialUsoResponse;
import br.edu.ifmt.sgmd.dto.RelatorioEstoqueResponse;
import br.edu.ifmt.sgmd.dto.RelatorioMovimentacoesResponse;
import br.edu.ifmt.sgmd.service.RelatorioService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return relatorioService.dashboard();
    }

    @GetMapping("/estoque")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public RelatorioEstoqueResponse estoque(@RequestParam(required = false) Long categoriaId) {
        return relatorioService.estoque(categoriaId);
    }

    @GetMapping("/abaixo-minimo")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public List<MaterialResponse> abaixoMinimo(@RequestParam(required = false) Long categoriaId) {
        return relatorioService.abaixoDoMinimo(categoriaId);
    }

    @GetMapping("/falta")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public List<MaterialResponse> emFalta(@RequestParam(required = false) Long categoriaId) {
        return relatorioService.emFalta(categoriaId);
    }

    @GetMapping("/movimentacoes")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public RelatorioMovimentacoesResponse movimentacoes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) Long categoriaId) {
        return relatorioService.movimentacoes(inicio, fim, tipo, categoriaId);
    }

    @GetMapping("/consumo")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public RelatorioMovimentacoesResponse consumo(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Long categoriaId) {
        return relatorioService.movimentacoes(inicio, fim, "SAIDA", categoriaId);
    }

    @GetMapping("/consumo-turma")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public ConsumoTurmaResponse consumoTurma(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Long categoriaId) {
        return relatorioService.consumoTurma(inicio, fim, categoriaId);
    }

    @GetMapping("/mais-utilizados")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public MaterialUsoResponse maisUtilizados(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) Long categoriaId) {
        return relatorioService.maisUtilizados(inicio, fim, categoriaId);
    }

    @GetMapping("/pdf")
    @PreAuthorize("hasAnyRole('ADMIN','GESTOR','ALMOXARIFE')")
    public void pdf(@RequestParam(defaultValue = "estoque") String tipo,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                    @RequestParam(required = false) Long categoriaId,
                    HttpServletResponse response) throws IOException {
        LocalDate dataInicio = inicio != null ? inicio : LocalDate.now().withDayOfMonth(1);
        LocalDate dataFim = fim != null ? fim : LocalDate.now();
        relatorioService.gerarPdf(tipo, dataInicio, dataFim, categoriaId, response);
    }
}
