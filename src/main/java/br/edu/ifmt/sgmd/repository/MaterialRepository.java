package br.edu.ifmt.sgmd.repository;

import br.edu.ifmt.sgmd.domain.Material;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MaterialRepository extends JpaRepository<Material, Long> {

    @Query("""
            select distinct m from Material m
            left join fetch m.estoque
            join fetch m.categoria
            where m.ativo = true
            order by m.nome
            """)
    List<Material> listarAtivos();

    @Query("""
            select m from Material m
            join fetch m.estoque
            join fetch m.categoria
            where m.id = :id
            """)
    Optional<Material> buscarComEstoque(Long id);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCategoriaId(Long categoriaId);
}
