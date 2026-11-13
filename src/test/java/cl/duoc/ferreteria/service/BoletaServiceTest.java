package cl.duoc.ferreteria.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cl.duoc.ferreteria.dto.BoletaDto;
import cl.duoc.ferreteria.dto.CheckoutRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.repository.ProductoRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas de la lógica de compra con la base H2 (cada prueba se revierte al terminar). */
@SpringBootTest
@ActiveProfiles("h2")
@Transactional
class BoletaServiceTest {

    @Autowired
    private BoletaService boletas;

    @Autowired
    private ProductoRepository productos;

    private CheckoutRequest compra(String metodo, String entrega, String cupon, CheckoutRequest.Item... items) {
        CheckoutRequest.Formulario form = new CheckoutRequest.Formulario(
                "Ana", "Pérez", "ana@gmail.com", "Calle Falsa 123", "", "Región de Coquimbo", "La Serena", "", entrega, metodo);
        return new CheckoutRequest(form, List.of(items), cupon);
    }

    private int stock(String id) {
        return productos.findById(id).orElseThrow().getStock();
    }

    @Test
    void compraAprobadaCalculaTotalesYDescuentaStock() {
        int antes = stock("MC001");
        BoletaDto b = boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC001", 2)), null);

        assertEquals("Pagada", b.status());
        assertNull(b.failureReason());
        assertEquals(11980, b.totals().gross());
        assertEquals(11980, b.totals().total());
        assertEquals(10067, b.totals().net());
        assertEquals(1913, b.totals().iva());
        assertEquals(1, b.items().size());
        assertEquals(5990, b.items().get(0).unitPrice());
        assertEquals(antes - 2, stock("MC001"));
    }

    @Test
    void usaElPrecioConOfertaDelProducto() {
        BoletaDto b = boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC002", 1)), null);
        assertEquals(6367, b.items().get(0).unitPrice());
        assertEquals(6367, b.totals().total());
    }

    @Test
    void despachoSeCobraBajo50000() {
        BoletaDto b = boletas.crear(compra("tarjeta", "despacho", null, new CheckoutRequest.Item("MC001", 1)), null);
        assertEquals(4990, b.delivery().cost());
        assertEquals(5990 + 4990, b.totals().total());
    }

    @Test
    void cuponDa10PorCientoYElDespachoPasaAGratis() {
        BoletaDto b = boletas.crear(compra("tarjeta", "despacho", "contratista10", new CheckoutRequest.Item("MC001", 10)), null);
        assertEquals(59900, b.totals().gross());
        assertEquals(5990, b.totals().discount());
        assertEquals(0, b.delivery().cost());
        assertEquals(53910, b.totals().total());
        assertEquals("CONTRATISTA10", b.coupon().code());
        assertEquals(10, b.coupon().percent());
    }

    @Test
    void pagoRechazadoGuardaLaBoletaPeroNoDescuentaStock() {
        int antes = stock("MC001");
        BoletaDto b = boletas.crear(compra("tarjeta-rechazada", "retiro", null, new CheckoutRequest.Item("MC001", 3)), null);

        assertEquals("Rechazada", b.status());
        assertNotNull(b.failureReason());
        assertEquals(antes, stock("MC001"));
    }

    @Test
    void stockInsuficienteNoCreaLaBoleta() {
        ApiException ex = assertThrows(ApiException.class,
                () -> boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC002", 11)), null));
        assertEquals(400, ex.getStatus().value());
        assertTrue(ex.getErrores().get("cart").contains("No hay stock suficiente"));
    }

    @Test
    void carritoVacioOProductosInexistentesSeRechazan() {
        ApiException vacio = assertThrows(ApiException.class, () -> boletas.crear(compra("tarjeta", "retiro", null), null));
        assertEquals("Tu carrito está vacío.", vacio.getErrores().get("cart"));

        ApiException fantasma = assertThrows(ApiException.class,
                () -> boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("NOEXISTE", 1)), null));
        assertEquals("Tu carrito está vacío.", fantasma.getErrores().get("cart"));
    }

    @Test
    void cantidadesDebenSerPositivas() {
        ApiException ex = assertThrows(ApiException.class,
                () -> boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC001", 0)), null));
        assertTrue(ex.getErrores().containsKey("cart"));
    }

    @Test
    void formularioInvalidoDevuelveErroresPorCampo() {
        CheckoutRequest.Formulario malo = new CheckoutRequest.Formulario(
                "", "Pérez", "ana@hotmail.com", "Calle 1", "", "Región de Coquimbo", "Santiago", "", "volando", "bitcoin");
        CheckoutRequest req = new CheckoutRequest(malo, List.of(new CheckoutRequest.Item("MC001", 1)), null);

        ApiException ex = assertThrows(ApiException.class, () -> boletas.crear(req, null));
        assertTrue(ex.getErrores().containsKey("name"));
        assertTrue(ex.getErrores().containsKey("email"));
        assertTrue(ex.getErrores().containsKey("region"));
        assertTrue(ex.getErrores().containsKey("deliveryId"));
        assertTrue(ex.getErrores().containsKey("paymentMethod"));
    }

    @Test
    void sinFormularioSeRechaza() {
        assertThrows(ApiException.class, () -> boletas.crear(new CheckoutRequest(null, List.of(), null), null));
    }

    @Test
    void agrupaLosItemsRepetidos() {
        BoletaDto b = boletas.crear(compra("tarjeta", "retiro", null,
                new CheckoutRequest.Item("MC001", 1), new CheckoutRequest.Item("MC001", 2)), null);
        assertEquals(1, b.items().size());
        assertEquals(3, b.items().get(0).quantity());
    }

    @Test
    void numeroConFormatoFechaGuionCorrelativo() {
        BoletaDto primera = boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC001", 1)), null);
        BoletaDto segunda = boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC001", 1)), null);

        assertTrue(primera.number().matches("^\\d{8}-\\d{3}$"));
        String prefijo = primera.number().substring(0, 9);
        assertTrue(segunda.number().startsWith(prefijo));
        int n1 = Integer.parseInt(primera.number().substring(9));
        int n2 = Integer.parseInt(segunda.number().substring(9));
        assertEquals(n1 + 1, n2);
    }

    @Test
    void conSesionLaBoletaQuedaAsociadaAlUsuario() {
        BoletaDto b = boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC001", 1)), "contratista@gmail.com");
        assertEquals("189998880", b.userRun());

        BoletaDto invitado = boletas.crear(compra("tarjeta", "retiro", null, new CheckoutRequest.Item("MC001", 1)), null);
        assertNull(invitado.userRun());
    }

    @Test
    void listarYObtenerBoletas() {
        assertEquals(4, boletas.listar().size());
        assertEquals("20260928-001", boletas.obtener("20260928-001").number());
        assertThrows(ApiException.class, () -> boletas.obtener("00000000-000"));
    }

    @Test
    void generaElSiguienteNumeroDelDia() {
        String numero = boletas.generarNumero(java.time.LocalDate.of(2026, 9, 28));
        assertEquals("20260928-002", numero);
        assertEquals("20300101-001", boletas.generarNumero(java.time.LocalDate.of(2030, 1, 1)));
    }
}
