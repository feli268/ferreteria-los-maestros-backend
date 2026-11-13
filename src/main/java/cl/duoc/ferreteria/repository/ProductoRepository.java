package cl.duoc.ferreteria.repository;

import cl.duoc.ferreteria.model.Producto;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductoRepository extends JpaRepository<Producto, String> {

    List<Producto> findAllByOrderByOrdenAsc();

    long countByCategoriaId(String categoriaId);

    Optional<Producto> findTopByOrderByOrdenDesc();

    /** Bloquea las filas para que dos compras simultáneas no vendan el mismo stock dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id in :ids")
    List<Producto> bloquearPorIds(@Param("ids") Collection<String> ids);
}
