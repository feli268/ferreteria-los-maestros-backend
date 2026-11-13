package cl.duoc.ferreteria.repository;

import cl.duoc.ferreteria.model.Rol;
import cl.duoc.ferreteria.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndRunNot(String email, String run);

    long countByRol(Rol rol);

    List<Usuario> findAllByOrderByApellidosAscNombreAsc();
}
