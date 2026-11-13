package cl.duoc.ferreteria.dto;

/** Datos para registrar, crear o editar un usuario. */
public record UsuarioRequest(
        String run,
        String name,
        String lastname,
        String email,
        String password,
        String passwordConfirm,
        String role,
        String region,
        String comuna,
        String address) {
}
