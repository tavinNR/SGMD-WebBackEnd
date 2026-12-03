package br.edu.ifmt.sgmd.repository;

import br.edu.ifmt.sgmd.domain.Estoque;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface EstoqueRepository extends JpaRepository<Estoque, Long> {

    Optional<Estoque> findByMaterialId(Long materialId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estoque e join fetch e.material m join fetch m.categoria where e.material.id = :materialId")
    Optional<Estoque> buscarParaAtualizacao(Long materialId);
}
