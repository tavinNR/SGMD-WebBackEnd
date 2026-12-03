package br.edu.ifmt.sgmd.service;

import br.edu.ifmt.sgmd.domain.Categoria;
import br.edu.ifmt.sgmd.dto.CategoriaRequest;
import br.edu.ifmt.sgmd.dto.CategoriaResponse;
import br.edu.ifmt.sgmd.exception.ApiException;
import br.edu.ifmt.sgmd.repository.CategoriaRepository;
import br.edu.ifmt.sgmd.repository.MaterialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final MaterialRepository materialRepository;
    private final AuditoriaService auditoriaService;
    private final MapperService mapper;

    public CategoriaService(CategoriaRepository categoriaRepository,
                            MaterialRepository materialRepository,
                            AuditoriaService auditoriaService,
                            MapperService mapper) {
        this.categoriaRepository = categoriaRepository;
        this.materialRepository = materialRepository;
        this.auditoriaService = auditoriaService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findByAtivoTrueOrderByNomeAsc().stream()
                .map(mapper::categoria)
                .toList();
    }

    @Transactional
    public CategoriaResponse criar(CategoriaRequest request) {
        if (categoriaRepository.existsByNomeIgnoreCase(request.nome().trim())) {
            throw ApiException.regra("Já existe uma categoria com este nome.");
        }
        Categoria categoria = new Categoria();
        categoria.setNome(request.nome().trim());
        categoria.setDescricao(request.descricao());
        categoria.setAtivo(true);
        categoriaRepository.save(categoria);
        auditoriaService.registrar("CRIACAO", "Categoria", categoria.getId(), "Categoria " + categoria.getNome());
        return mapper.categoria(categoria);
    }

    @Transactional
    public CategoriaResponse atualizar(Long id, CategoriaRequest request) {
        Categoria categoria = buscarEntidade(id);
        String nome = request.nome().trim();
        if (!nome.equalsIgnoreCase(categoria.getNome())
                && categoriaRepository.existsByNomeIgnoreCase(nome)) {
            throw ApiException.regra("Já existe uma categoria com este nome.");
        }
        categoria.setNome(nome);
        categoria.setDescricao(request.descricao());
        categoriaRepository.save(categoria);
        auditoriaService.registrar("EDICAO", "Categoria", id, "Categoria " + nome);
        return mapper.categoria(categoria);
    }

    @Transactional
    public void desativar(Long id) {
        Categoria categoria = buscarEntidade(id);
        if (materialRepository.existsByCategoriaId(id)) {
            throw ApiException.regra("A categoria possui materiais vinculados e não pode ser desativada.");
        }
        categoria.setAtivo(false);
        categoriaRepository.save(categoria);
        auditoriaService.registrar("DESATIVACAO", "Categoria", id, "Categoria " + categoria.getNome());
    }

    @Transactional(readOnly = true)
    public Categoria buscarEntidade(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> ApiException.naoEncontrado("Categoria não encontrada."));
    }
}
