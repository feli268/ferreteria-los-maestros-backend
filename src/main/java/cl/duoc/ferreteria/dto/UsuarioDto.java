package cl.duoc.ferreteria.dto;

/** Usuario sin contraseña (nunca se devuelve). */
public record UsuarioDto(
        String run,
        String name,
        String lastname,
        String email,
        String role,
        String region,
        String comuna,
        String address) {
}
