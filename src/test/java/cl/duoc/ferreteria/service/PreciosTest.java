package cl.duoc.ferreteria.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PreciosTest {

    @Test
    void precioEfectivoAplicaElDescuentoDeOferta() {
        assertEquals(6367, Precios.precioEfectivo(7490, 15));
        assertEquals(38691, Precios.precioEfectivo(42990, 10));
        assertEquals(5990, Precios.precioEfectivo(5990, 0));
    }

    @Test
    void soloHayOfertaConDescuentoMayorACero() {
        assertTrue(Precios.enOferta(1));
        assertFalse(Precios.enOferta(0));
    }

    @Test
    void cuponesIgnoranMayusculasYEspacios() {
        assertEquals(10, Precios.porcentajeCupon("CONTRATISTA10"));
        assertEquals(10, Precios.porcentajeCupon("  maestro10 "));
        assertEquals(0, Precios.porcentajeCupon("NOEXISTE"));
        assertEquals(0, Precios.porcentajeCupon(null));
    }

    @Test
    void despachoGratisDesde50000() {
        assertEquals(0, Precios.costoEnvio("retiro", 1000));
        assertEquals(4990, Precios.costoEnvio("despacho", 49999));
        assertEquals(0, Precios.costoEnvio("despacho", 50000));
        assertEquals(0, Precios.costoEnvio("desconocido", 1000));
    }

    @Test
    void buscarEntregaDevuelveNullSiNoExiste() {
        assertEquals("Retiro en tienda", Precios.buscarEntrega("retiro").etiqueta());
        assertNull(Precios.buscarEntrega("volando"));
    }

    @Test
    void totalesConCuponYDespacho() {
        Precios.Totales t = Precios.calcularTotales(25000, 10, 4990);
        assertEquals(25000, t.bruto());
        assertEquals(2500, t.descuento());
        assertEquals(22500, t.trasDescuento());
        assertEquals(27490, t.total());
        assertEquals(23101, t.neto());
        assertEquals(t.total(), t.neto() + t.iva());
    }

    @Test
    void ivaSeSeparaDelPrecioFinal() {
        Precios.Totales t = Precios.calcularTotales(11900, 0, 0);
        assertEquals(10000, t.neto());
        assertEquals(1900, t.iva());
    }
}
