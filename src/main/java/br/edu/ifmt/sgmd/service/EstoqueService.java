package br.edu.ifmt.sgmd.service;

public package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Estoque;
import br.edu.ifmt.sgmd.domain.Material;
import br.edu.ifmt.sgmd.domain.Movimentacao;
import br.edu.ifmt.sgmd.domain.Requisicao;
import br.edu.ifmt.sgmd.domain.TipoMovimentacao;
import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.dto.EntradaRequest;
import br.edu.ifmt.sgmd.dto.EstoqueResumoResponse;
import br.edu.ifmt.sgmd.dto.MaterialResponse;
import br.edu.ifmt.sgmd.dto.MovimentacaoResponse;
import br.edu.ifmt.sgmd.dto.SaidaRequest;
import br.edu.ifmt.sgmd.exception.ApiException;
import br.edu.ifmt.sgmd.repository.EstoqueRepository;
import br.edu.ifmt.sgmd.repository.MovimentacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EstoqueService {

    private final EstoqueRepository estoqueRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final MaterialService materialService;
    private final UsuarioLogadoService usuarioLogadoService;
    private final AuditoriaService auditoriaService;
    private final MapperService mapper;

    public EstoqueService(EstoqueRepository estoqueRepository,
                          MovimentacaoRepository movimentacaoRepository,
                          MaterialService materialService,
                          UsuarioLogadoService usuarioLogadoService,
                          AuditoriaService auditoriaService,
                          MapperService mapper) {
        this.estoqueRepository = estoqueRepository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.materialService = materialService;
        this.usuarioLogadoService = usuarioLogadoService;
        this.auditoriaService = auditoriaService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public EstoqueResumoResponse resumo(String busca, Long categoriaId, String situacao) {
        List<MaterialResponse> materiais = materialService.listar(busca, categoriaId, situacao);
        long totalUnidades = materiais.stream().mapToLong(MaterialResponse::quantidadeAtual).sum();
        long emFalta = materiais.stream().filter(m -> m.quantidadeAtual() == 0).count();
        long abaixoMinimo = materiais.stream()
                .filter(m -> m.quantidadeAtual() > 0 && m.quantidadeAtual() <= m.estoqueMinimo())
                .count();
        long unidadesARepor = materiais.stream()
                .mapToLong(m -> Math.max(0, m.estoqueMinimo() - m.quantidadeAtual()))
                .sum();
        return new EstoqueResumoResponse(materiais, totalUnidades, emFalta, abaixoMinimo, unidadesARepor);
    }

    @Transactional
    public MovimentacaoResponse registrarEntrada(EntradaRequest request) {
        Estoque estoque = buscarEstoqueParaAtualizacao(request.materialId());
        Usuario usuario = usuarioLogadoService.atual();
        int saldoAnterior = estoque.getQuantidadeAtual();
        int saldoPosterior = saldoAnterior + request.quantidade();
        estoque.setQuantidadeAtual(saldoPosterior);
        estoqueRepository.save(estoque);

        Movimentacao movimentacao = novaMovimentacao(estoque.getMaterial(), usuario,
                TipoMovimentacao.ENTRADA, request.quantidade(), saldoAnterior, saldoPosterior, null);
        movimentacao.setLote(request.lote());
        movimentacao.setOrigem(request.origem().trim());
        movimentacao.setDocumentoFiscal(request.documentoFiscal());
        movimentacao.setObservacao(request.observacao());
        movimentacaoRepository.save(movimentacao);

        auditoriaService.registrar("ENTRADA_ESTOQUE", "Movimentacao", movimentacao.getId(),
                "%d %s de %s. Origem: %s. Saldo: %d -> %d".formatted(request.quantidade(),
                        estoque.getMaterial().getUnidadeMedida(), estoque.getMaterial().getNome(),
                        request.origem(), saldoAnterior, saldoPosterior));
        return mapper.movimentacao(movimentacao);
    }

    @Transactional
    public MovimentacaoResponse registrarSaida(SaidaRequest request) {
        return registrarSaidaManual(request, TipoMovimentacao.SAIDA);
    }

    @Transactional
    public MovimentacaoResponse registrarPerda(SaidaRequest request) {
        return registrarSaidaManual(request, TipoMovimentacao.PERDA);
    }

    @Transactional
    public void registrarSaidaPorRequisicao(Long materialId, int quantidade,
                                            Requisicao requisicao, Usuario usuario) {
        Estoque estoque = buscarEstoqueParaAtualizacao(materialId);
        if (estoque.getQuantidadeAtual() < quantidade) {
            throw ApiException.regra("Saldo insuficiente para %s. Disponível: %d."
                    .formatted(estoque.getMaterial().getNome(), estoque.getQuantidadeAtual()));
        }
        int saldoAnterior = estoque.getQuantidadeAtual();
        int saldoPosterior = saldoAnterior - quantidade;
        estoque.setQuantidadeAtual(saldoPosterior);
        estoqueRepository.save(estoque);

        Movimentacao movimentacao = novaMovimentacao(estoque.getMaterial(), usuario,
                TipoMovimentacao.SAIDA, quantidade, saldoAnterior, saldoPosterior, requisicao);
        movimentacao.setObservacao("Baixa pela requisição " + requisicao.getProtocolo());
        movimentacaoRepository.save(movimentacao);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> movimentacoesRecentes() {
        return movimentacaoRepository.listarRecentes().stream()
                .map(mapper::movimentacao)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> movimentacoesDaRequisicao(Long requisicaoId) {
        return movimentacaoRepository.findByRequisicaoId(requisicaoId).stream()
                .map(mapper::movimentacao)
                .toList();
    }

    @Transactional(readOnly = true)
    public Estoque buscarPorMaterial(Long materialId) {
        return estoqueRepository.findByMaterialId(materialId)
                .orElseThrow(() -> ApiException.naoEncontrado("Estoque não encontrado."));
    }

    private MovimentacaoResponse registrarSaidaManual(SaidaRequest request, TipoMovimentacao tipo) {
        Estoque estoque = buscarEstoqueParaAtualizacao(request.materialId());
        Usuario usuario = usuarioLogadoService.atual();
        int saldoAnterior = estoque.getQuantidadeAtual();
        if (saldoAnterior < request.quantidade()) {
            throw ApiException.regra("Saldo insuficiente. Disponível: %d %s."
                    .formatted(saldoAnterior, estoque.getMaterial().getUnidadeMedida()));
        }
        int saldoPosterior = saldoAnterior - request.quantidade();
        estoque.setQuantidadeAtual(saldoPosterior);
        estoqueRepository.save(estoque);

        Movimentacao movimentacao = novaMovimentacao(estoque.getMaterial(), usuario,
                tipo, request.quantidade(), saldoAnterior, saldoPosterior, null);
        String detalhe = request.motivo().trim();
        if (request.observacao() != null && !request.observacao().isBlank()) {
            detalhe += " | " + request.observacao().trim();
        }
        movimentacao.setOrigem(detalhe.length() > 160 ? detalhe.substring(0, 160) : detalhe);
        movimentacao.setObservacao(detalhe);
        movimentacaoRepository.save(movimentacao);

        auditoriaService.registrar(tipo == TipoMovimentacao.PERDA ? "PERDA_ESTOQUE" : "SAIDA_ESTOQUE",
                "Movimentacao", movimentacao.getId(),
                "%d %s de %s. Motivo: %s. Saldo: %d -> %d".formatted(request.quantidade(),
                        estoque.getMaterial().getUnidadeMedida(), estoque.getMaterial().getNome(),
                        request.motivo(), saldoAnterior, saldoPosterior));
        return mapper.movimentacao(movimentacao);
    }

    private Estoque buscarEstoqueParaAtualizacao(Long materialId) {
        return estoqueRepository.buscarParaAtualizacao(materialId)
                .orElseThrow(() -> ApiException.naoEncontrado("Estoque não encontrado para o material."));
    }

    private Movimentacao novaMovimentacao(Material material, Usuario usuario, TipoMovimentacao tipo,
                                          int quantidade, int saldoAnterior, int saldoPosterior,
                                          Requisicao requisicao) {
        Movimentacao movimentacao = new Movimentacao();
        movimentacao.setMaterial(material);
        movimentacao.setUsuario(usuario);
        movimentacao.setTipo(tipo);
        movimentacao.setQuantidade(quantidade);
        movimentacao.setSaldoAnterior(saldoAnterior);
        movimentacao.setSaldoPosterior(saldoPosterior);
        movimentacao.setRequisicao(requisicao);
        return movimentacao;
    }
}
 {
    
}
