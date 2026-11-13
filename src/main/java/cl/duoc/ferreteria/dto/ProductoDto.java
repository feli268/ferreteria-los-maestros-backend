package cl.duoc.ferreteria.dto;

public record ProductoDto(
        String id,
        String name,
        String categoryId,
        String subcategory,
        String brand,
        int price,
        int discountPercent,
        int stock,
        int criticalStock,
        String icon,
        String description) {
}
