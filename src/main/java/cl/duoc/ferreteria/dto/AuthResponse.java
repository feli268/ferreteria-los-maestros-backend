package cl.duoc.ferreteria.dto;

/** Respuesta del login: el token JWT que debe enviarse en "Authorization: Bearer ...". */
public record AuthResponse(String token, String tokenType, long expiresIn, UsuarioDto user) {
}
