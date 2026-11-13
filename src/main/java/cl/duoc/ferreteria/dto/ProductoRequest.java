package cl.duoc.ferreteria.dto;

/** Datos para crear o editar un producto. El código (id) solo se usa al crear. */
public record ProductoRequest(
        String id,
        String name,
        String categoryId,
        String subcategory,
        String brand,
        Integer price,
        Integer discountPercent,
        Integer stock,
        Integer criticalStock,
        String icon,
        String description) {
}
