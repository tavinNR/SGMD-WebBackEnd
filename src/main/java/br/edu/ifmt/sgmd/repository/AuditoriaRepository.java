package br.edu.ifmt.sgmd.repository;

import br.edu.ifmt.sgmd.domain.Auditoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    List<Auditoria> findTop200ByOrderByDataHoraDesc();
}
