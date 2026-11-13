package cl.duoc.ferreteria.controller;

import cl.duoc.ferreteria.dto.UsuarioDto;
import cl.duoc.ferreteria.dto.UsuarioRequest;
import cl.duoc.ferreteria.security.UsuarioActual;
import cl.duoc.ferreteria.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
@Tag(name = "Usuarios", description = "Mantenedor de usuarios y roles (solo Administrador)")
public class UsuarioController {

    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    @Operation(summary = "Listar usuarios")
    public List<UsuarioDto> listar() {
        return usuarios.listar();
    }

    @GetMapping("/{run}")
    @Operation(summary = "Detalle de un usuario por RUN (sin puntos ni guion)")
    public UsuarioDto obtener(@PathVariable String run) {
        return usuarios.obtener(run);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear usuario con rol")
    public UsuarioDto crear(@RequestBody UsuarioRequest req) {
        return usuarios.crear(req);
    }

    @PutMapping("/{run}")
    @Operation(summary = "Actualizar usuario (datos, rol y contraseña opcional)")
    public UsuarioDto actualizar(@PathVariable String run, @RequestBody UsuarioRequest req) {
        return usuarios.actualizar(run, req);
    }

    @DeleteMapping("/{run}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar usuario", description = "No se puede eliminar al último administrador ni a uno mismo (409).")
    public void eliminar(@PathVariable String run) {
        usuarios.eliminar(run, UsuarioActual.email());
    }
}
