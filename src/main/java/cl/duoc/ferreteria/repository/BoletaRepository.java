package cl.duoc.ferreteria.repository;

import cl.duoc.ferreteria.model.Boleta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    Optional<Boleta> findByNumero(String numero);

    List<Boleta> findAllByOrderByFechaDesc();

    List<Boleta> findByNumeroStartingWith(String prefijo);

    /** ¿Algún detalle de boleta usa este producto? (impide borrarlo). */
    @Query("select count(d) > 0 from DetalleBoleta d where d.producto.id = :productoId")
    boolean productoTieneVentas(@Param("productoId") String productoId);

    /** Al eliminar un usuario sus boletas se conservan como compras de invitado. */
    @Modifying
    @Query("update Boleta b set b.usuario = null where b.usuario.run = :run")
    int desvincularUsuario(@Param("run") String run);
}
