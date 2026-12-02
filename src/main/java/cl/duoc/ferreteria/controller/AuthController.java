package cl.duoc.ferreteria.controller;

import cl.duoc.ferreteria.dto.AuthResponse;
import cl.duoc.ferreteria.dto.LoginRequest;
import cl.duoc.ferreteria.dto.UsuarioDto;
import cl.duoc.ferreteria.dto.UsuarioRequest;
import cl.duoc.ferreteria.security.UsuarioActual;
import cl.duoc.ferreteria.service.AuthService;
import cl.duoc.ferreteria.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Login con JWT, registro de clientes y perfil propio")
public class AuthController {

    private final AuthService auth;
    private final UsuarioService usuarios;

    public AuthController(AuthService auth, UsuarioService usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Devuelve un token JWT para usar en el encabezado Authorization: Bearer TOKEN.")
    public AuthResponse login(@RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @PostMapping("/renovar")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Renovar el token",
            description = "Con un token vigente entrega uno nuevo, con la expiración reiniciada y el rol actual del usuario. Un token vencido o inválido responde 401.")
    public AuthResponse renovar() {
        return auth.renovar(UsuarioActual.email());
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un cliente", description = "Crea una cuenta con rol Cliente (aunque se envíe otro rol).")
    public UsuarioDto registrar(@RequestBody UsuarioRequest req) {
        return usuarios.registrar(req);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Datos del usuario con sesión iniciada")
    public UsuarioDto yo() {
        return usuarios.obtenerPorEmail(UsuarioActual.email());
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Actualizar mi perfil", description = "Cambia los datos de contacto y, opcionalmente, la contraseña. Nunca el rol.")
    public UsuarioDto actualizarPerfil(@RequestBody UsuarioRequest req) {
        return usuarios.actualizarPerfil(UsuarioActual.email(), req);
    }
}
