package cl.duoc.ferreteria.controller;

import cl.duoc.ferreteria.dto.CategoriaDto;
import cl.duoc.ferreteria.dto.CategoriaRequest;
import cl.duoc.ferreteria.service.CategoriaService;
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
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías", description = "Lectura pública; crear, editar y eliminar solo el Administrador")
public class CategoriaController {

    private final CategoriaService categorias;

    public CategoriaController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    @Operation(summary = "Listar categorías (público)")
    public List<CategoriaDto> listar() {
        return categorias.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una categoría (público)")
    public CategoriaDto obtener(@PathVariable String id) {
        return categorias.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crear categoría (Administrador)")
    public CategoriaDto crear(@RequestBody CategoriaRequest req) {
        return categorias.crear(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Actualizar categoría (Administrador)")
    public CategoriaDto actualizar(@PathVariable String id, @RequestBody CategoriaRequest req) {
        return categorias.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Eliminar categoría (Administrador)", description = "Falla con 409 si la categoría todavía tiene productos.")
    public void eliminar(@PathVariable String id) {
        categorias.eliminar(id);
    }
}
