package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Distribuicao;
import br.edu.ifmt.sgmd.domain.ItemRequisicao;
import br.edu.ifmt.sgmd.domain.Material;
import br.edu.ifmt.sgmd.domain.Perfil;
import br.edu.ifmt.sgmd.domain.Requisicao;
import br.edu.ifmt.sgmd.domain.StatusRequisicao;
import br.edu.ifmt.sgmd.domain.Usuario;
import br.edu.ifmt.sgmd.dto.DistribuicaoRequest;
import br.edu.ifmt.sgmd.dto.RejeicaoRequest;
import br.edu.ifmt.sgmd.dto.RequisicaoRequest;
import br.edu.ifmt.sgmd.dto.RequisicaoResponse;
import br.edu.ifmt.sgmd.exception.ApiException;
import br.edu.ifmt.sgmd.repository.DistribuicaoRepository;
import br.edu.ifmt.sgmd.repository.RequisicaoRepository;
import br.edu.ifmt.sgmd.util.DocumentoUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RequisicaoService {

    private final RequisicaoRepository requisicaoRepository;
    private final DistribuicaoRepository distribuicaoRepository;
    private final MaterialService materialService;
    private final EstoqueService estoqueService;
    private final UsuarioLogadoService usuarioLogadoService;
    private final AuditoriaService auditoriaService;
    private final MapperService mapper;

    public RequisicaoService(RequisicaoRepository requisicaoRepository,
                             DistribuicaoRepository distribuicaoRepository,
                             MaterialService materialService,
                             EstoqueService estoqueService,
                             UsuarioLogadoService usuarioLogadoService,
                             AuditoriaService auditoriaService,
                             MapperService mapper) {
        this.requisicaoRepository = requisicaoRepository;
        this.distribuicaoRepository = distribuicaoRepository;
        this.materialService = materialService;
        this.estoqueService = estoqueService;
        this.usuarioLogadoService = usuarioLogadoService;
        this.auditoriaService = auditoriaService;
        this.mapper = mapper;
    }

    @Transactional
    public RequisicaoResponse criar(RequisicaoRequest request) {
        Usuario solicitante = usuarioLogadoService.atual();
        validarItensUnicos(request.itens());

        Requisicao requisicao = new Requisicao();
        requisicao.setSolicitante(solicitante);
        requisicao.setTurmaDestino(request.turmaDestino().trim());
        requisicao.setFinalidade(request.finalidade().trim());
        requisicao.setObservacao(request.observacao());
        requisicao.setStatus(StatusRequisicao.PENDENTE);
        requisicao.setProtocolo(gerarProtocolo());

        for (RequisicaoRequest.ItemRequisicaoRequest itemRequest : request.itens()) {
            Material material = materialService.buscarEntidade(itemRequest.materialId());
            validarDisponibilidade(material, itemRequest.quantidade());

            ItemRequisicao item = new ItemRequisicao();
            item.setMaterial(material);
            item.setQuantidadeSolicitada(itemRequest.quantidade());
            item.setQuantidadeEntregue(0);
            requisicao.adicionarItem(item);
        }

        validarDuplicidade(requisicao);
        requisicaoRepository.save(requisicao);

        auditoriaService.registrar("CRIACAO", "Requisicao", requisicao.getId(),
                "Requisição %s criada para a turma %s".formatted(requisicao.getProtocolo(),
                        requisicao.getTurmaDestino()));
        return mapper.requisicao(requisicao);
    }

    @Transactional(readOnly = true)
    public List<RequisicaoResponse> listar(String status) {
        Usuario usuario = usuarioLogadoService.atual();
        List<Requisicao> requisicoes = usuario.getPerfil() == Perfil.REQUISITANTE
                ? requisicaoRepository.listarPorSolicitante(usuario.getId())
                : requisicaoRepository.listarTodas();

        StatusRequisicao filtro = parseStatus(status);
        return requisicoes.stream()
                .filter(requisicao -> filtro == null || requisicao.getStatus() == filtro)
                .map(mapper::requisicao)
                .toList();
    }

    @Transactional(readOnly = true)
    public RequisicaoResponse buscar(Long id) {
        Requisicao requisicao = buscarEntidade(id);
        Usuario usuario = usuarioLogadoService.atual();
        if (usuario.getPerfil() == Perfil.REQUISITANTE
                && !requisicao.getSolicitante().getId().equals(usuario.getId())) {
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Você só pode consultar as suas próprias solicitações.");
        }
        return mapper.requisicao(requisicao);
    }

    @Transactional(readOnly = true)
    public Requisicao buscarEntidade(Long id) {
        return requisicaoRepository.buscarComItens(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Requisição não encontrada."));
    }

    @Transactional
    public RequisicaoResponse aprovar(Long id) {
        Requisicao requisicao = buscarEntidade(id);
        if (requisicao.getStatus() != StatusRequisicao.PENDENTE) {
            throw ApiException.regra("Somente requisições pendentes podem ser aprovadas.");
        }
        for (ItemRequisicao item : requisicao.getItens()) {
            validarDisponibilidade(item.getMaterial(), item.getQuantidadeSolicitada());
        }

        requisicao.setStatus(StatusRequisicao.APROVADA);
        requisicao.setAnalisadoEm(LocalDateTime.now());
        requisicao.setAnalisadoPor(usuarioLogadoService.atual());
        requisicaoRepository.save(requisicao);

        auditoriaService.registrar("APROVACAO", "Requisicao", id,
                "Requisição %s aprovada".formatted(requisicao.getProtocolo()));
        return mapper.requisicao(requisicao);
    }

    @Transactional
    public RequisicaoResponse rejeitar(Long id, RejeicaoRequest request) {
        Requisicao requisicao = buscarEntidade(id);
        if (requisicao.getStatus() != StatusRequisicao.PENDENTE) {
            throw ApiException.regra("Somente requisições pendentes podem ser rejeitadas.");
        }

        requisicao.setStatus(StatusRequisicao.REJEITADA);
        requisicao.setAnalisadoEm(LocalDateTime.now());
        requisicao.setAnalisadoPor(usuarioLogadoService.atual());
        requisicao.setMotivoRejeicao(request.motivo().trim());
        requisicaoRepository.save(requisicao);

        auditoriaService.registrar("REJEICAO", "Requisicao", id,
                "Requisição %s rejeitada. Motivo: %s".formatted(requisicao.getProtocolo(),
                        request.motivo()));
        return mapper.requisicao(requisicao);
    }

    @Transactional
    public RequisicaoResponse distribuir(Long id, DistribuicaoRequest request) {
        Requisicao requisicao = buscarEntidade(id);
        if (requisicao.getStatus() != StatusRequisicao.APROVADA) {
            throw ApiException.regra("A requisição precisa estar aprovada e ainda não entregue.");
        }
        if (requisicao.getDistribuicao() != null) {
            throw ApiException.regra("Esta requisição já possui uma entrega registrada.");
        }

        Map<Long, Integer> quantidades = resolverQuantidades(requisicao, request.itens());
        Usuario entregador = usuarioLogadoService.atual();

        for (ItemRequisicao item : requisicao.getItens()) {
            int quantidade = quantidades.getOrDefault(item.getId(), 0);
            if (quantidade == 0) {
                continue;
            }
            validarDisponibilidade(item.getMaterial(), quantidade);
            estoqueService.registrarSaidaPorRequisicao(item.getMaterial().getId(), quantidade,
                    requisicao, entregador);
            item.setQuantidadeEntregue(quantidade);
        }

        Distribuicao distribuicao = new Distribuicao();
        distribuicao.setRequisicao(requisicao);
        distribuicao.setEntreguePor(entregador);
        distribuicao.setRecebedorNome(request.recebedorNome().trim());
        distribuicao.setRecebedorDocumento(DocumentoUtils.somenteDigitos(request.recebedorDocumento()));
        distribuicao.setObservacao(request.observacao());
        distribuicaoRepository.save(distribuicao);
        requisicao.setDistribuicao(distribuicao);

        requisicao.setStatus(StatusRequisicao.ENTREGUE);
        requisicaoRepository.save(requisicao);

        auditoriaService.registrar("DISTRIBUICAO", "Requisicao", id,
                "Entrega da requisição %s para %s. Documento: %s".formatted(
                        requisicao.getProtocolo(), distribuicao.getRecebedorNome(),
                        DocumentoUtils.mascararDocumento(distribuicao.getRecebedorDocumento())));
        return mapper.requisicao(requisicao);
    }

    private void validarItensUnicos(List<RequisicaoRequest.ItemRequisicaoRequest> itens) {
        Set<Long> ids = new HashSet<>();
        for (RequisicaoRequest.ItemRequisicaoRequest item : itens) {
            if (!ids.add(item.materialId())) {
                throw ApiException.invalido("Um mesmo material não pode aparecer mais de uma vez na solicitação.");
            }
        }
    }

    private void validarDisponibilidade(Material material, int quantidade) {
        if (!material.isAtivo()) {
            throw ApiException.regra("O material %s está desativado.".formatted(material.getNome()));
        }
        int saldo = material.getEstoque() != null ? material.getEstoque().getQuantidadeAtual() : 0;
        if (saldo < quantidade) {
            throw ApiException.regra("Estoque insuficiente para %s. Solicitado: %d, disponível: %d."
                    .formatted(material.getNome(), quantidade, saldo));
        }
    }

    private void validarDuplicidade(Requisicao nova) {
        List<Requisicao> similares = requisicaoRepository.buscarSimilaresPendentes(
                nova.getSolicitante().getId(), StatusRequisicao.PENDENTE, nova.getTurmaDestino());

        boolean duplicada = similares.stream()
                .filter(requisicao -> requisicao.getFinalidade().equalsIgnoreCase(nova.getFinalidade()))
                .anyMatch(requisicao -> mesmosItens(requisicao, nova));

        if (duplicada) {
            throw ApiException.regra("Já existe uma solicitação pendente com os mesmos itens para esta turma.");
        }
    }

    private boolean mesmosItens(Requisicao existente, Requisicao nova) {
        if (existente.getItens().size() != nova.getItens().size()) {
            return false;
        }
        Map<Long, Integer> quantidadesExistentes = new HashMap<>();
        for (ItemRequisicao item : existente.getItens()) {
            quantidadesExistentes.put(item.getMaterial().getId(), item.getQuantidadeSolicitada());
        }
        for (ItemRequisicao item : nova.getItens()) {
            if (!item.getQuantidadeSolicitada().equals(quantidadesExistentes.get(item.getMaterial().getId()))) {
                return false;
            }
        }
        return true;
    }

    private Map<Long, Integer> resolverQuantidades(Requisicao requisicao,
                                                   List<DistribuicaoRequest.EntregaItem> itensInformados) {
        Map<Long, Integer> quantidades = new HashMap<>();
        Map<Long, ItemRequisicao> itensDaRequisicao = new HashMap<>();
        for (ItemRequisicao item : requisicao.getItens()) {
            itensDaRequisicao.put(item.getId(), item);
        }

        if (itensInformados == null || itensInformados.isEmpty()) {
            for (ItemRequisicao item : requisicao.getItens()) {
                quantidades.put(item.getId(), item.getQuantidadeSolicitada());
            }
            return quantidades;
        }

        for (DistribuicaoRequest.EntregaItem entrega : itensInformados) {
            ItemRequisicao item = itensDaRequisicao.get(entrega.itemId());
            if (item == null) {
                throw ApiException.invalido("Item de requisição inválido.");
            }
            if (entrega.quantidade() > item.getQuantidadeSolicitada()) {
                throw ApiException.regra("A quantidade entregue não pode ser maior que a solicitada para %s."
                        .formatted(item.getMaterial().getNome()));
            }
            quantidades.put(item.getId(), entrega.quantidade());
        }

        if (quantidades.values().stream().allMatch(quantidade -> quantidade == 0)) {
            throw ApiException.regra("Informe ao menos um item com quantidade entregue.");
        }
        return quantidades;
    }

    private String gerarProtocolo() {
        int ano = LocalDate.now().getYear();
        long sequencia = requisicaoRepository.count() + 1;
        String protocolo;
        do {
            protocolo = "SGMD-%d-%04d".formatted(ano, sequencia++);
        } while (requisicaoRepository.existsByProtocolo(protocolo));
        return protocolo;
    }

    private StatusRequisicao parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return StatusRequisicao.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.invalido("Status de requisição inválido.");
        }
    }
}
