package cl.duoc.ferreteria.repository;

import cl.duoc.ferreteria.model.Categoria;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, String> {

    List<Categoria> findAllByOrderByOrdenAsc();

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, String id);

    Optional<Categoria> findTopByOrderByOrdenDesc();
}
