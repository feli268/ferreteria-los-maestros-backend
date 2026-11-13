package cl.duoc.ferreteria.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.duoc.ferreteria.dto.CategoriaDto;
import cl.duoc.ferreteria.dto.CategoriaRequest;
import cl.duoc.ferreteria.dto.ProductoDto;
import cl.duoc.ferreteria.dto.ProductoRequest;
import cl.duoc.ferreteria.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class CatalogoServiceTest {

    @Autowired
    private ProductoService productos;

    @Autowired
    private CategoriaService categorias;

    private ProductoRequest producto(String id, String categoria, Integer precio) {
        return new ProductoRequest(id, "Llave inglesa 10 pulgadas", categoria, "Manuales", "Stanley", precio, 0, 25, 5, "🔧", "Llave ajustable");
    }

    // ---------------------------------------------------------------- productos

    @Test
    void listaLosProductosEnElOrdenDeLaTienda() {
        assertEquals(17, productos.listar().size());
        assertEquals("MC001", productos.listar().get(0).id());
        assertEquals("Cemento Melón blanco 25 kg", productos.obtener("MC002").name());
    }

    @Test
    void creaUnProductoConElCodigoEnMayusculas() {
        ProductoDto creado = productos.crear(producto("he005", "herramientas", 9990));
        assertEquals("HE005", creado.id());
        assertEquals(9990, creado.price());
        assertEquals(18, productos.listar().size());
        assertEquals("HE005", productos.listar().get(17).id());
    }

    @Test
    void noPermiteCodigosRepetidosNiCategoriasInexistentes() {
        ApiException repetido = assertThrows(ApiException.class, () -> productos.crear(producto("MC001", "herramientas", 100)));
        assertEquals(409, repetido.getStatus().value());
        assertTrue(repetido.getErrores().containsKey("id"));

        ApiException sinCategoria = assertThrows(ApiException.class, () -> productos.crear(producto("HE006", "no-existe", 100)));
        assertTrue(sinCategoria.getErrores().containsKey("categoryId"));
    }

    @Test
    void validaPrecioYDescuento() {
        ApiException ex = assertThrows(ApiException.class, () -> productos.crear(producto("HE007", "herramientas", -5)));
        assertTrue(ex.getErrores().containsKey("price"));

        ProductoRequest conDescuentoAlto = new ProductoRequest("HE008", "Pala", "herramientas", "", "", 1000, 95, 5, 1, null, "");
        ApiException desc = assertThrows(ApiException.class, () -> productos.crear(conDescuentoAlto));
        assertTrue(desc.getErrores().containsKey("discountPercent"));
    }

    @Test
    void actualizaUnProductoExistente() {
        ProductoDto editado = productos.actualizar("MC001", producto(null, "mat-construccion", 6500));
        assertEquals(6500, editado.price());
        assertEquals("MC001", editado.id());
        assertThrows(ApiException.class, () -> productos.actualizar("NOEXISTE", producto(null, "herramientas", 1)));
    }

    @Test
    void noSeBorraUnProductoConVentasPeroSiUnoNuevo() {
        ApiException conVentas = assertThrows(ApiException.class, () -> productos.eliminar("MC001"));
        assertEquals(409, conVentas.getStatus().value());

        productos.crear(producto("HE009", "herramientas", 5000));
        productos.eliminar("HE009");
        assertThrows(ApiException.class, () -> productos.obtener("HE009"));
    }

    // ---------------------------------------------------------------- categorías

    @Test
    void creaUnaCategoriaConIdDerivadoDelNombre() {
        CategoriaDto creada = categorias.crear(new CategoriaRequest("Jardinería y riego", "🌱", "Mangueras y herramientas de jardín."));
        assertEquals("jardineria-y-riego", creada.id());
        assertEquals(6, categorias.listar().size());
        assertEquals("jardineria-y-riego", categorias.listar().get(5).id());
    }

    @Test
    void noPermiteNombresRepetidosNiVacios() {
        ApiException repetida = assertThrows(ApiException.class,
                () -> categorias.crear(new CategoriaRequest("herramientas", "", "")));
        assertEquals(409, repetida.getStatus().value());

        ApiException vacia = assertThrows(ApiException.class, () -> categorias.crear(new CategoriaRequest("   ", "", "")));
        assertTrue(vacia.getErrores().containsKey("name"));

        ApiException simbolos = assertThrows(ApiException.class, () -> categorias.crear(new CategoriaRequest("***", "", "")));
        assertTrue(simbolos.getErrores().containsKey("name"));
    }

    @Test
    void editaUnaCategoria() {
        CategoriaDto editada = categorias.actualizar("pinturas", new CategoriaRequest("Pinturas y barnices", "🎨", "Terminaciones."));
        assertEquals("pinturas", editada.id());
        assertEquals("Pinturas y barnices", editada.name());
    }

    @Test
    void noSeBorraUnaCategoriaConProductos() {
        ApiException ex = assertThrows(ApiException.class, () -> categorias.eliminar("herramientas"));
        assertEquals(409, ex.getStatus().value());
        assertTrue(ex.getMessage().contains("producto(s)"));

        categorias.crear(new CategoriaRequest("Temporal", "", ""));
        categorias.eliminar("temporal");
        assertThrows(ApiException.class, () -> categorias.obtener("temporal"));
    }
}
