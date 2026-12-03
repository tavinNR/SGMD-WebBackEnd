package br.edu.ifmt.sgmd.repository;

import br.edu.ifmt.sgmd.domain.Perfil;
import br.edu.ifmt.sgmd.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByCpf(String cpf);

    List<Usuario> findAllByOrderByNomeAsc();

    List<Usuario> findByPerfilAndAtivoTrueOrderByNomeAsc(Perfil perfil);
}
