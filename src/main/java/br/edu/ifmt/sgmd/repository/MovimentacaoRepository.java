package br.edu.ifmt.sgmd.repository;

import br.edu.ifmt.sgmd.domain.Movimentacao;
import br.edu.ifmt.sgmd.domain.TipoMovimentacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {

    @Query("""
            select m from Movimentacao m
            join fetch m.material mat
            join fetch mat.categoria
            join fetch m.usuario
            left join fetch m.requisicao
            order by m.dataHora desc
            limit 50
            """)
    List<Movimentacao> listarRecentes();

    @Query("""
            select m from Movimentacao m
            join fetch m.material mat
            join fetch mat.categoria
            join fetch m.usuario
            left join fetch m.requisicao
            where m.dataHora between :inicio and :fim
              and (:tipo is null or m.tipo = :tipo)
              and (:categoriaId is null or mat.categoria.id = :categoriaId)
            order by m.dataHora desc
            """)
    List<Movimentacao> buscarNoPeriodo(LocalDateTime inicio, LocalDateTime fim,
                                       TipoMovimentacao tipo, Long categoriaId);

    @Query("""
            select m from Movimentacao m
            join fetch m.material mat
            join fetch mat.categoria
            join fetch m.usuario
            left join fetch m.requisicao
            where m.requisicao.id = :requisicaoId
            order by m.dataHora asc
            """)
    List<Movimentacao> findByRequisicaoId(Long requisicaoId);
}
