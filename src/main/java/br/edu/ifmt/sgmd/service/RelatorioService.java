package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Material;
import br.edu.ifmt.sgmd.domain.Movimentacao;
import br.edu.ifmt.sgmd.domain.StatusRequisicao;
import br.edu.ifmt.sgmd.domain.TipoMovimentacao;
import br.edu.ifmt.sgmd.dto.ConsumoTurmaResponse;
import br.edu.ifmt.sgmd.dto.DashboardResponse;
import br.edu.ifmt.sgmd.dto.MaterialResponse;
import br.edu.ifmt.sgmd.dto.MaterialUsoResponse;
import br.edu.ifmt.sgmd.dto.MovimentacaoResponse;
import br.edu.ifmt.sgmd.dto.RelatorioEstoqueResponse;
import br.edu.ifmt.sgmd.dto.RelatorioMovimentacoesResponse;
import br.edu.ifmt.sgmd.dto.RequisicaoResponse;
import br.edu.ifmt.sgmd.repository.MaterialRepository;
import br.edu.ifmt.sgmd.repository.MovimentacaoRepository;
import br.edu.ifmt.sgmd.repository.RequisicaoRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RelatorioService {

    private final MaterialService materialService;
    private final MovimentacaoRepository movimentacaoRepository;
    private final RequisicaoRepository requisicaoRepository;
    private final RequisicaoService requisicaoService;
    private final MapperService mapper;

    public RelatorioService(MaterialService materialService,
                            MovimentacaoRepository movimentacaoRepository,
                            RequisicaoRepository requisicaoRepository,
                            RequisicaoService requisicaoService,
                            MapperService mapper) {
        this.materialService = materialService;
        this.movimentacaoRepository = movimentacaoRepository;
        this.requisicaoRepository = requisicaoRepository;
        this.requisicaoService = requisicaoService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        List<MaterialResponse> materiais = materialService.listar(null, null, null);
        List<MaterialResponse> alertas = materiais.stream()
                .filter(material -> material.quantidadeAtual() <= material.estoqueMinimo())
                .sorted(Comparator.comparingInt(MaterialResponse::quantidadeAtual))
                .toList();

        long totalUnidades = materiais.stream().mapToLong(MaterialResponse::quantidadeAtual).sum();
        long emFalta = materiais.stream().filter(material -> material.quantidadeAtual() == 0).count();
        long abaixoMinimo = materiais.stream()
                .filter(material -> material.quantidadeAtual() > 0
                        && material.quantidadeAtual() <= material.estoqueMinimo())
                .count();

        List<RequisicaoResponse> recentes = requisicaoService.listar(null).stream()
                .limit(5)
                .toList();

        List<MovimentacaoResponse> movimentacoes = movimentacaoRepository.listarRecentes().stream()
                .limit(8)
                .map(mapper::movimentacao)
                .toList();

        DashboardResponse.Indicadores indicadores = new DashboardResponse.Indicadores(
                materiais.size(), totalUnidades, emFalta, abaixoMinimo,
                requisicaoRepository.countByStatus(StatusRequisicao.PENDENTE),
                requisicaoRepository.countByStatus(StatusRequisicao.APROVADA),
                requisicaoRepository.countByStatus(StatusRequisicao.ENTREGUE)
        );
        return new DashboardResponse(indicadores, alertas.stream().limit(6).toList(), recentes, movimentacoes);
    }

    @Transactional(readOnly = true)
    public RelatorioEstoqueResponse estoque(Long categoriaId) {
        List<MaterialResponse> materiais = materialService.listar(null, categoriaId, null);
        long totalUnidades = materiais.stream().mapToLong(MaterialResponse::quantidadeAtual).sum();
        long emFalta = materiais.stream().filter(material -> material.quantidadeAtual() == 0).count();
        long abaixoMinimo = materiais.stream()
                .filter(material -> material.quantidadeAtual() <= material.estoqueMinimo())
                .count();
        return new RelatorioEstoqueResponse(materiais, totalUnidades, emFalta, abaixoMinimo);
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> abaixoDoMinimo(Long categoriaId) {
        return materialService.listar(null, categoriaId, null).stream()
                .filter(material -> material.quantidadeAtual() <= material.estoqueMinimo())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> emFalta(Long categoriaId) {
        return materialService.listar(null, categoriaId, null).stream()
                .filter(material -> material.quantidadeAtual() == 0)
                .toList();
    }

    @Transactional(readOnly = true)
    public RelatorioMovimentacoesResponse movimentacoes(LocalDate inicio, LocalDate fim,
                                                        String tipo, Long categoriaId) {
        TipoMovimentacao tipoFiltro = parseTipo(tipo);
        List<Movimentacao> movimentacoes = buscarMovimentacoes(inicio, fim, tipoFiltro, categoriaId);

        Map<Long, Acumulado> acumulados = new LinkedHashMap<>();
        for (Movimentacao movimentacao : movimentacoes) {
            Material material = movimentacao.getMaterial();
            Acumulado acumulado = acumulados.computeIfAbsent(material.getId(),
                    id -> new Acumulado(material));
            switch (movimentacao.getTipo()) {
                case ENTRADA, DEVOLUCAO -> acumulado.entradas += movimentacao.getQuantidade();
                case SAIDA -> acumulado.saidas += movimentacao.getQuantidade();
                case PERDA -> acumulado.perdas += movimentacao.getQuantidade();
            }
        }

        List<RelatorioMovimentacoesResponse.Linha> linhas = acumulados.values().stream()
                .sorted(Comparator.comparing(acumulado -> acumulado.material.getNome()))
                .map(acumulado -> new RelatorioMovimentacoesResponse.Linha(
                        acumulado.material.getId(),
                        acumulado.material.getCodigo(),
                        acumulado.material.getNome(),
                        acumulado.material.getCategoria().getNome(),
                        acumulado.material.getUnidadeMedida(),
                        acumulado.entradas,
                        acumulado.saidas,
                        acumulado.perdas,
                        acumulado.material.getEstoque() != null
                                ? acumulado.material.getEstoque().getQuantidadeAtual() : 0
                ))
                .toList();

        long totalEntradas = linhas.stream().mapToLong(RelatorioMovimentacoesResponse.Linha::entradas).sum();
        long totalSaidas = linhas.stream().mapToLong(RelatorioMovimentacoesResponse.Linha::saidas).sum();
        long totalPerdas = linhas.stream().mapToLong(RelatorioMovimentacoesResponse.Linha::perdas).sum();
        return new RelatorioMovimentacoesResponse(inicio, fim, totalEntradas, totalSaidas, totalPerdas, linhas);
    }

    @Transactional(readOnly = true)
    public ConsumoTurmaResponse consumoTurma(LocalDate inicio, LocalDate fim, Long categoriaId) {
        List<Movimentacao> movimentacoes = buscarMovimentacoes(inicio, fim, TipoMovimentacao.SAIDA, categoriaId)
                .stream().filter(movimentacao -> movimentacao.getRequisicao() != null).toList();

        Map<String, Set<Long>> requisicoesPorTurma = new LinkedHashMap<>();
        Map<String, Long> quantidadePorTurma = new LinkedHashMap<>();
        for (Movimentacao movimentacao : movimentacoes) {
            String turma = movimentacao.getRequisicao().getTurmaDestino();
            requisicoesPorTurma.computeIfAbsent(turma, chave -> new LinkedHashSet<>())
                    .add(movimentacao.getRequisicao().getId());
            quantidadePorTurma.merge(turma, (long) movimentacao.getQuantidade(), Long::sum);
        }

        List<ConsumoTurmaResponse.Linha> linhas = requisicoesPorTurma.entrySet().stream()
                .map(entry -> new ConsumoTurmaResponse.Linha(entry.getKey(),
                        entry.getValue().size(), quantidadePorTurma.getOrDefault(entry.getKey(), 0L)))
                .sorted(Comparator.comparingLong(ConsumoTurmaResponse.Linha::quantidade).reversed())
                .toList();
        long total = linhas.stream().mapToLong(ConsumoTurmaResponse.Linha::quantidade).sum();
        return new ConsumoTurmaResponse(linhas, total);
    }

    @Transactional(readOnly = true)
    public MaterialUsoResponse maisUtilizados(LocalDate inicio, LocalDate fim, Long categoriaId) {
        List<Movimentacao> movimentacoes = buscarMovimentacoes(inicio, fim, TipoMovimentacao.SAIDA, categoriaId);

        Map<Long, Acumulado> acumulados = new HashMap<>();
        for (Movimentacao movimentacao : movimentacoes) {
            Material material = movimentacao.getMaterial();
            Acumulado acumulado = acumulados.computeIfAbsent(material.getId(), id -> new Acumulado(material));
            acumulado.saidas += movimentacao.getQuantidade();
        }

        List<MaterialUsoResponse.Linha> linhas = acumulados.values().stream()
                .sorted(Comparator.comparingLong((Acumulado acumulado) -> acumulado.saidas).reversed())
                .limit(10)
                .map(acumulado -> new MaterialUsoResponse.Linha(
                        acumulado.material.getId(),
                        acumulado.material.getCodigo(),
                        acumulado.material.getNome(),
                        acumulado.material.getUnidadeMedida(),
                        acumulado.saidas))
                .toList();
        return new MaterialUsoResponse(linhas);
    }

    public void gerarPdf(String tipo, LocalDate inicio, LocalDate fim, Long categoriaId,
                         HttpServletResponse response) throws IOException {
        String tipoRelatorio = tipo == null ? "estoque" : tipo.toLowerCase();
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"relatorio-sgmd-%s.pdf\"".formatted(tipoRelatorio));

        Document document = new Document(PageSize.A4.rotate(), 28, 28, 32, 32);
        PdfWriter.getInstance(document, response.getOutputStream());
        document.open();

        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(20, 45, 38));
        Font subtitulo = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(83, 102, 92));
        Font cabecalho = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
        Font corpo = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);

        document.add(new Paragraph("SGMD - Sistema de Gestão de Materiais Didáticos", titulo));
        document.add(new Paragraph("Relatório de %s | Período: %s a %s".formatted(
                nomeRelatorio(tipoRelatorio), inicio, fim), subtitulo));
        document.add(new Paragraph("Emitido em " + LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), subtitulo));
        document.add(new Paragraph(" ", subtitulo));

        if ("movimentacoes".equals(tipoRelatorio) || "consumo".equals(tipoRelatorio)) {
            RelatorioMovimentacoesResponse relatorio = movimentacoes(inicio, fim,
                    "consumo".equals(tipoRelatorio) ? "SAIDA" : null, categoriaId);
            PdfPTable tabela = new PdfPTable(new float[]{2.2f, 4.2f, 2.2f, 1.4f, 1.4f, 1.4f, 1.6f});
            adicionarCabecalho(tabela, cabecalho, "Código", "Material", "Categoria",
                    "Entradas", "Saídas", "Perdas", "Saldo");
            for (RelatorioMovimentacoesResponse.Linha linha : relatorio.itens()) {
                adicionarCelula(tabela, corpo, linha.codigo());
                adicionarCelula(tabela, corpo, linha.nome());
                adicionarCelula(tabela, corpo, linha.categoria());
                adicionarCelula(tabela, corpo, String.valueOf(linha.entradas()));
                adicionarCelula(tabela, corpo, String.valueOf(linha.saidas()));
                adicionarCelula(tabela, corpo, String.valueOf(linha.perdas()));
                adicionarCelula(tabela, corpo, String.valueOf(linha.saldoAtual()));
            }
            document.add(tabela);
            document.add(new Paragraph("Total de entradas: %d | Total de saídas: %d | Total de perdas: %d"
                    .formatted(relatorio.totalEntradas(), relatorio.totalSaidas(), relatorio.totalPerdas()),
                    subtitulo));
        } else if ("turmas".equals(tipoRelatorio)) {
            ConsumoTurmaResponse relatorio = consumoTurma(inicio, fim, categoriaId);
            PdfPTable tabela = new PdfPTable(new float[]{4f, 2f, 2f});
            adicionarCabecalho(tabela, cabecalho, "Turma", "Requisições", "Quantidade consumida");
            for (ConsumoTurmaResponse.Linha linha : relatorio.itens()) {
                adicionarCelula(tabela, corpo, linha.turma());
                adicionarCelula(tabela, corpo, String.valueOf(linha.requisicoes()));
                adicionarCelula(tabela, corpo, String.valueOf(linha.quantidade()));
            }
            document.add(tabela);
        } else {
            List<MaterialResponse> materiais = "falta".equals(tipoRelatorio)
                    ? emFalta(categoriaId)
                    : "abaixo-minimo".equals(tipoRelatorio)
                    ? abaixoDoMinimo(categoriaId)
                    : materialService.listar(null, categoriaId, null);
            PdfPTable tabela = new PdfPTable(new float[]{1.6f, 4.2f, 2.4f, 1.4f, 1.6f, 1.8f, 1.6f});
            adicionarCabecalho(tabela, cabecalho, "Código", "Material", "Categoria",
                    "Un.", "Saldo", "Estoque mínimo", "Situação");
            for (MaterialResponse material : materiais) {
                adicionarCelula(tabela, corpo, material.codigo());
                adicionarCelula(tabela, corpo, material.nome());
                adicionarCelula(tabela, corpo, material.categoria());
                adicionarCelula(tabela, corpo, material.unidadeMedida());
                adicionarCelula(tabela, corpo, String.valueOf(material.quantidadeAtual()));
                adicionarCelula(tabela, corpo, String.valueOf(material.estoqueMinimo()));
                adicionarCelula(tabela, corpo, material.situacao());
            }
            document.add(tabela);
        }

        document.close();
    }

    private List<Movimentacao> buscarMovimentacoes(LocalDate inicio, LocalDate fim,
                                                   TipoMovimentacao tipo, Long categoriaId) {
        LocalDate inicioFinal = inicio != null ? inicio : LocalDate.now().withDayOfMonth(1);
        LocalDate fimFinal = fim != null ? fim : LocalDate.now();
        if (fimFinal.isBefore(inicioFinal)) {
            throw br.edu.ifmt.sgmd.exception.ApiException.invalido("A data final não pode ser anterior à inicial.");
        }
        return movimentacaoRepository.buscarNoPeriodo(
                inicioFinal.atStartOfDay(),
                fimFinal.atTime(LocalTime.MAX),
                tipo,
                categoriaId);
    }

    private TipoMovimentacao parseTipo(String tipo) {
        if (tipo == null || tipo.isBlank() || "TODOS".equalsIgnoreCase(tipo)) {
            return null;
        }
        try {
            return TipoMovimentacao.valueOf(tipo.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw br.edu.ifmt.sgmd.exception.ApiException.invalido("Tipo de movimentação inválido.");
        }
    }

    private String nomeRelatorio(String tipo) {
        return switch (tipo) {
            case "movimentacoes" -> "Movimentações";
            case "consumo" -> "Consumo por material";
            case "turmas" -> "Consumo por turma";
            case "falta" -> "Itens em falta";
            case "abaixo-minimo" -> "Itens abaixo do mínimo";
            default -> "Estoque atual";
        };
    }

    private void adicionarCabecalho(PdfPTable tabela, Font fonte, String... titulos) {
        for (String titulo : titulos) {
            PdfPCell celula = new PdfPCell(new Phrase(titulo, fonte));
            celula.setBackgroundColor(new Color(36, 91, 70));
            celula.setPadding(5);
            celula.setHorizontalAlignment(Element.ALIGN_LEFT);
            tabela.addCell(celula);
        }
    }

    private void adicionarCelula(PdfPTable tabela, Font fonte, String texto) {
        PdfPCell celula = new PdfPCell(new Phrase(texto == null ? "" : texto, fonte));
        celula.setPadding(4);
        tabela.addCell(celula);
    }

    private static class Acumulado {
        private final Material material;
        private long entradas;
        private long saidas;
        private long perdas;

        private Acumulado(Material material) {
            this.material = material;
        }
    }
}
