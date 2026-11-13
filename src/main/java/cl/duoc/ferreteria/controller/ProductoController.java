package cl.duoc.ferreteria.controller;

import cl.duoc.ferreteria.dto.ProductoDto;
import cl.duoc.ferreteria.dto.ProductoRequest;
import cl.duoc.ferreteria.service.ProductoService;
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
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Lectura pública (la tienda); crear, editar y eliminar solo el Administrador")
public class ProductoController {

    private final ProductoService productos;

    public ProductoController(ProductoService productos) {
        this.productos = productos;
    }

    @GetMapping
    @Operation(summary = "Listar productos (público)")
    public List<ProductoDto> listar() {
        return productos.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un producto (público)")
    public ProductoDto obtener(@PathVariable String id) {
        return productos.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crear producto (Administrador)")
    public ProductoDto crear(@RequestBody ProductoRequest req) {
        return productos.crear(req);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Actualizar producto (Administrador)")
    public ProductoDto actualizar(@PathVariable String id, @RequestBody ProductoRequest req) {
        return productos.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Eliminar producto (Administrador)", description = "Falla con 409 si el producto tiene ventas registradas.")
    public void eliminar(@PathVariable String id) {
        productos.eliminar(id);
    }
}
