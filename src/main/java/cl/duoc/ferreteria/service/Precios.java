package cl.duoc.ferreteria.service;

import java.util.List;
import java.util.Map;

/**
 * Reglas de precios, cupones, despacho e IVA. Son funciones puras (sin base de datos),
 * por lo que se prueban fácilmente. Replican exactamente el cálculo del frontend.
 */
public final class Precios {

    /** IVA chileno. Los precios de lista ya lo incluyen: el neto se obtiene dividiendo. */
    public static final double IVA = 0.19;
    public static final int ENVIO_GRATIS_DESDE = 50000;

    /** Cupones simulados: código -> porcentaje de descuento. */
    public static final Map<String, Integer> CUPONES = Map.of("CONTRATISTA10", 10, "MAESTRO10", 10);

    public record OpcionEntrega(String id, String etiqueta, int costo, Integer gratisDesde) {
    }

    public static final List<OpcionEntrega> ENTREGAS = List.of(
            new OpcionEntrega("retiro", "Retiro en tienda", 0, null),
            new OpcionEntrega("despacho", "Despacho a domicilio / obra", 4990, ENVIO_GRATIS_DESDE));

    public static final List<String> METODOS_PAGO = List.of("tarjeta", "transferencia", "tarjeta-rechazada");

    /** Resultado del cálculo de una compra (todo en pesos chilenos enteros). */
    public record Totales(int bruto, int descuento, int trasDescuento, int envio, int neto, int iva, int total) {
    }

    private Precios() {
    }

    public static boolean enOferta(int descuentoPorcentaje) {
        return descuentoPorcentaje > 0;
    }

    /** Precio que paga el cliente (con IVA incluido y la oferta aplicada). */
    public static int precioEfectivo(int precio, int descuentoPorcentaje) {
        if (!enOferta(descuentoPorcentaje)) {
            return precio;
        }
        return (int) Math.round(precio * (1 - descuentoPorcentaje / 100.0));
    }

    /** Porcentaje del cupón o 0 si el código no es válido. */
    public static int porcentajeCupon(String codigo) {
        if (codigo == null) {
            return 0;
        }
        return CUPONES.getOrDefault(codigo.trim().toUpperCase(), 0);
    }

    public static OpcionEntrega buscarEntrega(String id) {
        return ENTREGAS.stream().filter(e -> e.id().equals(id)).findFirst().orElse(null);
    }

    /** Costo del despacho según la opción elegida y el monto (ya con descuento). */
    public static int costoEnvio(String entregaId, int montoTrasDescuento) {
        OpcionEntrega opcion = buscarEntrega(entregaId);
        if (opcion == null) {
            return 0;
        }
        if (opcion.gratisDesde() != null && montoTrasDescuento >= opcion.gratisDesde()) {
            return 0;
        }
        return opcion.costo();
    }

    /** Calcula descuento por cupón, despacho, total y la separación neto / IVA. */
    public static Totales calcularTotales(int bruto, int cuponPorcentaje, int envio) {
        int descuento = (int) Math.round(bruto * (cuponPorcentaje / 100.0));
        int trasDescuento = bruto - descuento;
        int total = trasDescuento + envio;
        int neto = (int) Math.round(total / (1 + IVA));
        int iva = total - neto;
        return new Totales(bruto, descuento, trasDescuento, envio, neto, iva, total);
    }
}
