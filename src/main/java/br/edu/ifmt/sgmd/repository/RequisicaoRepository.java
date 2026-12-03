package br.edu.ifmt.sgmd.repository;

import br.edu.ifmt.sgmd.domain.Requisicao;
import br.edu.ifmt.sgmd.domain.StatusRequisicao;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RequisicaoRepository extends JpaRepository<Requisicao, Long> {

    @EntityGraph(attributePaths = {"solicitante", "itens", "itens.material", "itens.material.categoria", "distribuicao", "distribuicao.entreguePor", "analisadoPor"})
    @Query("select distinct r from Requisicao r order by r.criadoEm desc")
    List<Requisicao> listarTodas();

    @EntityGraph(attributePaths = {"solicitante", "itens", "itens.material", "itens.material.categoria", "distribuicao", "distribuicao.entreguePor", "analisadoPor"})
    @Query("select distinct r from Requisicao r where r.solicitante.id = :solicitanteId order by r.criadoEm desc")
    List<Requisicao> listarPorSolicitante(Long solicitanteId);

    @EntityGraph(attributePaths = {"solicitante", "itens", "itens.material", "itens.material.categoria", "distribuicao", "distribuicao.entreguePor", "analisadoPor"})
    @Query("select distinct r from Requisicao r where r.id = :id")
    Optional<Requisicao> buscarComItens(Long id);

    @Query("""
            select distinct r from Requisicao r
            join fetch r.solicitante
            join fetch r.itens i
            join fetch i.material
            where r.solicitante.id = :solicitanteId
              and r.status = :status
              and r.turmaDestino = :turma
            order by r.criadoEm desc
            """)
    List<Requisicao> buscarSimilaresPendentes(Long solicitanteId, StatusRequisicao status, String turma);

    long countByStatus(StatusRequisicao status);

    boolean existsByProtocolo(String protocolo);

    long count();
}
