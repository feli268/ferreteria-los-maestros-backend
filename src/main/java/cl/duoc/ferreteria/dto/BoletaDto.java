package cl.duoc.ferreteria.dto;

import java.time.Instant;
import java.util.List;

/** Boleta (orden de compra) con el mismo formato que usa el frontend. */
public record BoletaDto(
        String number,
        Instant createdAt,
        String status,
        String failureReason,
        String userRun,
        Cliente customer,
        Direccion address,
        Entrega delivery,
        String paymentMethod,
        Cupon coupon,
        List<Linea> items,
        Totales totals) {

    public record Cliente(String name, String lastname, String email) {
    }

    public record Direccion(String street, String apartment, String region, String comuna, String notes) {
    }

    public record Entrega(String id, String label, int cost) {
    }

    public record Cupon(String code, int percent) {
    }

    public record Linea(String productId, String name, String icon, String categoryId, int quantity, int unitPrice, int subtotal) {
    }

    public record Totales(int gross, int discount, int afterDiscount, int shipping, int net, int iva, int total) {
    }
}
