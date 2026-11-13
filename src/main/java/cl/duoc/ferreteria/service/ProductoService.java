package cl.duoc.ferreteria.service;

import cl.duoc.ferreteria.dto.ProductoDto;
import cl.duoc.ferreteria.dto.ProductoRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.model.Producto;
import cl.duoc.ferreteria.repository.BoletaRepository;
import cl.duoc.ferreteria.repository.CategoriaRepository;
import cl.duoc.ferreteria.repository.ProductoRepository;
import cl.duoc.ferreteria.util.Errores;
import cl.duoc.ferreteria.util.Mapeador;
import cl.duoc.ferreteria.util.Texto;
import cl.duoc.ferreteria.util.Validador;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de negocio del catálogo: CRUD de productos con sus validaciones. */
@Service
public class ProductoService {

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final BoletaRepository boletas;

    public ProductoService(ProductoRepository productos, CategoriaRepository categorias, BoletaRepository boletas) {
        this.productos = productos;
        this.categorias = categorias;
        this.boletas = boletas;
    }

    @Transactional(readOnly = true)
    public List<ProductoDto> listar() {
        return productos.findAllByOrderByOrdenAsc().stream().map(Mapeador::aDto).toList();
    }

    @Transactional(readOnly = true)
    public ProductoDto obtener(String id) {
        return Mapeador.aDto(buscar(id));
    }

    @Transactional
    public ProductoDto crear(ProductoRequest req) {
        validar(req, true).lanzarSiHay();
        String id = Texto.limpio(req.id()).toUpperCase();
        if (productos.existsById(id)) {
            String mensaje = "Ya existe un producto con este código.";
            throw ApiException.conflicto(mensaje, Map.of("id", mensaje));
        }
        Producto producto = new Producto();
        producto.setId(id);
        aplicar(producto, req);
        producto.setOrden(productos.findTopByOrderByOrdenDesc().map(p -> p.getOrden() + 1).orElse(1));
        return Mapeador.aDto(productos.save(producto));
    }

    @Transactional
    public ProductoDto actualizar(String id, ProductoRequest req) {
        Producto producto = buscar(id);
        validar(req, false).lanzarSiHay();
        aplicar(producto, req);
        return Mapeador.aDto(productos.save(producto));
    }

    /** Un producto con ventas registradas no se puede borrar: rompería el historial de boletas. */
    @Transactional
    public void eliminar(String id) {
        Producto producto = buscar(id);
        if (boletas.productoTieneVentas(id)) {
            throw ApiException.conflicto("No se puede eliminar: el producto tiene ventas registradas.");
        }
        productos.delete(producto);
    }

    private Producto buscar(String id) {
        return productos.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("El producto \"" + id + "\" no existe."));
    }

    private Errores validar(ProductoRequest req, boolean crear) {
        Errores e = new Errores()
                .agregar("name", Validador.validarRequerido(req.name(), "El nombre", 100))
                .agregar("description", Validador.validarOpcional(req.description(), "La descripción", 500))
                .agregar("price", Validador.validarEnteroNoNegativo(req.price(), "El precio"))
                .agregar("stock", Validador.validarEnteroNoNegativo(req.stock(), "El stock"))
                .agregar("criticalStock", Validador.validarEnteroNoNegativo(req.criticalStock() == null ? 0 : req.criticalStock(), "El stock crítico"))
                .agregar("discountPercent", Validador.validarDescuento(req.discountPercent()))
                .agregar("brand", Validador.validarOpcional(req.brand(), "La marca", 60))
                .agregar("subcategory", Validador.validarOpcional(req.subcategory(), "La subcategoría", 60));
        if (crear) {
            e.agregar("id", Validador.validarCodigoProducto(req.id()));
        }
        if (req.categoryId() == null || !categorias.existsById(req.categoryId())) {
            e.agregar("categoryId", "Selecciona una categoría válida.");
        }
        return e;
    }

    private void aplicar(Producto producto, ProductoRequest req) {
        producto.setNombre(req.name().trim());
        producto.setCategoria(categorias.findById(req.categoryId()).orElseThrow());
        producto.setSubcategoria(Texto.limpio(req.subcategory()));
        producto.setMarca(Texto.limpio(req.brand()));
        producto.setPrecio(req.price());
        producto.setDescuento(req.discountPercent() == null ? 0 : req.discountPercent());
        producto.setStock(req.stock());
        producto.setStockCritico(req.criticalStock() == null ? 0 : req.criticalStock());
        producto.setIcono(Texto.limpio(req.icon()).isEmpty() ? "📦" : req.icon().trim());
        producto.setDescripcion(Texto.limpio(req.description()));
    }
}
