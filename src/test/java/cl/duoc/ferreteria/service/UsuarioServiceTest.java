package cl.duoc.ferreteria.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.duoc.ferreteria.dto.UsuarioDto;
import cl.duoc.ferreteria.dto.UsuarioRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.repository.BoletaRepository;
import cl.duoc.ferreteria.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService servicio;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private BoletaRepository boletas;

    @PersistenceContext
    private EntityManager em;

    private UsuarioRequest nuevo(String run, String email, String rol) {
        return new UsuarioRequest(run, "Luis", "Mora", email, "clave1", "clave1", rol,
                "Región de Coquimbo", "La Serena", "Calle Uno 123");
    }

    @Test
    void registroPublicoSiempreCreaUnClienteConContrasenaCifrada() {
        UsuarioDto creado = servicio.registrar(nuevo("123456785", "luis@gmail.com", "Administrador"));

        assertEquals("Cliente", creado.role());
        assertEquals("123456785", creado.run());
        String guardada = usuarios.findById("123456785").orElseThrow().getPassword();
        assertNotEquals("clave1", guardada);
        assertTrue(guardada.startsWith("$2"), "debe ser un hash BCrypt");
    }

    @Test
    void registroConRunInvalidoDevuelveElErrorDelCampo() {
        ApiException ex = assertThrows(ApiException.class,
                () -> servicio.registrar(nuevo("111111112", "luis2@gmail.com", null)));
        assertEquals(400, ex.getStatus().value());
        assertTrue(ex.getErrores().containsKey("run"));
    }

    @Test
    void noPermiteCorreosNiRunRepetidos() {
        ApiException correo = assertThrows(ApiException.class,
                () -> servicio.registrar(nuevo("123456785", "admin@duoc.cl", null)));
        assertEquals(409, correo.getStatus().value());
        assertTrue(correo.getErrores().containsKey("email"));

        ApiException run = assertThrows(ApiException.class,
                () -> servicio.registrar(nuevo("111111111", "otro@gmail.com", null)));
        assertEquals(409, run.getStatus().value());
        assertTrue(run.getErrores().containsKey("run"));
    }

    @Test
    void elAdministradorPuedeCrearUnVendedor() {
        UsuarioDto creado = servicio.crear(nuevo("123456785", "vende@gmail.com", "Vendedor"));
        assertEquals("Vendedor", creado.role());
    }

    @Test
    void crearConRolInvalidoSeRechaza() {
        ApiException ex = assertThrows(ApiException.class,
                () -> servicio.crear(nuevo("123456785", "x@gmail.com", "Gerente")));
        assertTrue(ex.getErrores().containsKey("role"));
    }

    @Test
    void actualizarCambiaDatosYContrasenaOpcional() {
        UsuarioRequest cambios = new UsuarioRequest(null, "Felipe", "Cortés R.", "contratista@gmail.com", "nueva1", "nueva1",
                null, "Región de Coquimbo", "Coquimbo", "Otra calle 55");
        UsuarioDto editado = servicio.actualizar("189998880", cambios);

        assertEquals("Cortés R.", editado.lastname());
        assertEquals("Coquimbo", editado.comuna());
        assertEquals("Cliente", editado.role());
    }

    @Test
    void noSePuedeQuitarElRolAlUltimoAdministrador() {
        UsuarioRequest cambios = new UsuarioRequest(null, "Eduardo", "Contreras", "admin@duoc.cl", null, null,
                "Vendedor", "Región de Coquimbo", "La Serena", "Av. Balmaceda 1020");
        ApiException ex = assertThrows(ApiException.class, () -> servicio.actualizar("111111111", cambios));
        assertEquals("Debe existir al menos un administrador.", ex.getErrores().get("role"));
    }

    @Test
    void elPerfilPropioNuncaCambiaElRol() {
        UsuarioRequest cambios = new UsuarioRequest(null, "Dario", "Sagredo", "vendedor@profesor.duoc.cl", null, null,
                "Administrador", "Región de Coquimbo", "Coquimbo", "Nueva dirección 1");
        UsuarioDto editado = servicio.actualizarPerfil("vendedor@profesor.duoc.cl", cambios);

        assertEquals("Vendedor", editado.role());
        assertEquals("Nueva dirección 1", editado.address());
    }

    @Test
    void noSePuedeEliminarAlUltimoAdministradorNiAUnoMismo() {
        ApiException ultimo = assertThrows(ApiException.class,
                () -> servicio.eliminar("111111111", "vendedor@profesor.duoc.cl"));
        assertEquals("Debe existir al menos un administrador.", ultimo.getMessage());

        ApiException yo = assertThrows(ApiException.class,
                () -> servicio.eliminar("111111111", "admin@duoc.cl"));
        assertTrue(yo.getMessage().contains("tu propio usuario"));
    }

    @Test
    void alEliminarUnUsuarioSusBoletasSeConservanComoCompraDeInvitado() {
        servicio.eliminar("189998880", "admin@duoc.cl");
        em.flush();
        em.clear();

        assertTrue(usuarios.findById("189998880").isEmpty());
        assertNull(boletas.findByNumero("20260928-001").orElseThrow().getUsuario());
    }

    @Test
    void obtenerUsuarioInexistenteDa404() {
        ApiException ex = assertThrows(ApiException.class, () -> servicio.obtener("999999999"));
        assertEquals(404, ex.getStatus().value());
        assertEquals("admin@duoc.cl", servicio.obtenerPorEmail("ADMIN@duoc.cl").email());
        assertEquals(4, servicio.listar().size());
    }
}
