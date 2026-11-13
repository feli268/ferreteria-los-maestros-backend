package cl.duoc.ferreteria.dto;

import java.util.List;

/** Solicitud de compra: datos del cliente y de entrega, ítems del carrito y cupón opcional. */
public record CheckoutRequest(Formulario form, List<Item> items, String couponCode) {

    public record Formulario(
            String name,
            String lastname,
            String email,
            String street,
            String apartment,
            String region,
            String comuna,
            String notes,
            String deliveryId,
            String paymentMethod) {
    }

    /** Un producto del carrito: código y cantidad. */
    public record Item(String id, Integer qty) {
    }
}
