package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Categoria;
import br.edu.ifmt.sgmd.domain.Estoque;
import br.edu.ifmt.sgmd.domain.Material;
import br.edu.ifmt.sgmd.dto.MaterialRequest;
import br.edu.ifmt.sgmd.dto.MaterialResponse;
import br.edu.ifmt.sgmd.exception.ApiException;
import br.edu.ifmt.sgmd.repository.MaterialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MaterialService {

    private final MaterialRepository materialRepository;
    private final CategoriaService categoriaService;
    private final AuditoriaService auditoriaService;
    private final MapperService mapper;

    public MaterialService(MaterialRepository materialRepository,
                           CategoriaService categoriaService,
                           AuditoriaService auditoriaService,
                           MapperService mapper) {
        this.materialRepository = materialRepository;
        this.categoriaService = categoriaService;
        this.auditoriaService = auditoriaService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> listar(String busca, Long categoriaId, String situacao) {
        String termo = busca == null ? "" : busca.trim().toLowerCase();
        String filtroSituacao = situacao == null ? "" : situacao.trim().toUpperCase();

        return materialRepository.listarAtivos().stream()
                .filter(material -> categoriaId == null
                        || material.getCategoria().getId().equals(categoriaId))
                .filter(material -> termo.isBlank()
                        || material.getNome().toLowerCase().contains(termo)
                        || material.getCodigo().toLowerCase().contains(termo))
                .filter(material -> correspondeSituacao(material, filtroSituacao))
                .map(mapper::material)
                .toList();
    }

    @Transactional(readOnly = true)
    public MaterialResponse buscar(Long id) {
        return mapper.material(buscarEntidade(id));
    }

    @Transactional
    public MaterialResponse criar(MaterialRequest request) {
        String codigo = request.codigo().trim();
        if (materialRepository.existsByCodigoIgnoreCase(codigo)) {
            throw ApiException.regra("Já existe um material com este código.");
        }

        Categoria categoria = categoriaService.buscarEntidade(request.categoriaId());

        Material material = new Material();
        material.setCodigo(codigo);
        material.setNome(request.nome().trim());
        material.setDescricao(request.descricao());
        material.setCategoria(categoria);
        material.setUnidadeMedida(request.unidadeMedida().trim());
        material.setEstoqueMinimo(request.estoqueMinimo());
        material.setAtivo(true);

        Estoque estoque = new Estoque();
        estoque.setQuantidadeAtual(0);
        estoque.setLocalArmazenamento(request.localArmazenamento());
        material.vincularEstoque(estoque);

        materialRepository.save(material);
        auditoriaService.registrar("CRIACAO", "Material", material.getId(),
                "Material " + codigo + " - " + material.getNome());
        return mapper.material(material);
    }

    @Transactional
    public MaterialResponse atualizar(Long id, MaterialRequest request) {
        Material material = buscarEntidade(id);
        String codigo = request.codigo().trim();

        if (!codigo.equalsIgnoreCase(material.getCodigo())
                && materialRepository.existsByCodigoIgnoreCase(codigo)) {
            throw ApiException.regra("Já existe um material com este código.");
        }

        material.setCodigo(codigo);
        material.setNome(request.nome().trim());
        material.setDescricao(request.descricao());
        material.setCategoria(categoriaService.buscarEntidade(request.categoriaId()));
        material.setUnidadeMedida(request.unidadeMedida().trim());
        material.setEstoqueMinimo(request.estoqueMinimo());

        if (material.getEstoque() != null) {
            material.getEstoque().setLocalArmazenamento(request.localArmazenamento());
        }

        materialRepository.save(material);
        auditoriaService.registrar("EDICAO", "Material", id, "Material " + codigo + " atualizado");
        return mapper.material(material);
    }

    @Transactional
    public void desativar(Long id) {
        Material material = buscarEntidade(id);
        int saldo = material.getEstoque() != null ? material.getEstoque().getQuantidadeAtual() : 0;
        if (saldo > 0) {
            throw ApiException.regra("O material possui saldo em estoque. Registre a baixa antes de desativá-lo.");
        }
        material.setAtivo(false);
        materialRepository.save(material);
        auditoriaService.registrar("DESATIVACAO", "Material", id,
                "Material " + material.getCodigo() + " desativado");
    }

    @Transactional(readOnly = true)
    public Material buscarEntidade(Long id) {
        return materialRepository.buscarComEstoque(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Material não encontrado."));
    }

    private boolean correspondeSituacao(Material material, String situacao) {
        if (situacao.isBlank()) {
            return true;
        }
        int saldo = material.getEstoque() != null ? material.getEstoque().getQuantidadeAtual() : 0;
        return switch (situacao) {
            case "FALTA", "MISSING" -> saldo == 0;
            case "ABAIXO" -> saldo > 0 && saldo <= material.getEstoqueMinimo();
            case "OK", "AVAILABLE" -> saldo > material.getEstoqueMinimo();
            default -> true;
        };
    }
}
