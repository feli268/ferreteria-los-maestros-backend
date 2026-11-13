package cl.duoc.ferreteria.service;

import cl.duoc.ferreteria.dto.CategoriaDto;
import cl.duoc.ferreteria.dto.CategoriaRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.model.Categoria;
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

/** Lógica de negocio de las categorías. El id es el nombre convertido a "slug". */
@Service
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDto> listar() {
        return categorias.findAllByOrderByOrdenAsc().stream().map(Mapeador::aDto).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDto obtener(String id) {
        return Mapeador.aDto(buscar(id));
    }

    @Transactional
    public CategoriaDto crear(CategoriaRequest req) {
        String id = Texto.slugify(Texto.limpio(req.name()));
        validar(req, id, null).lanzarSiHay();
        if (categorias.existsById(id)) {
            throw nombreRepetido();
        }
        Categoria categoria = new Categoria();
        categoria.setId(id);
        categoria.setOrden(categorias.findTopByOrderByOrdenDesc().map(c -> c.getOrden() + 1).orElse(1));
        aplicar(categoria, req);
        return Mapeador.aDto(categorias.save(categoria));
    }

    @Transactional
    public CategoriaDto actualizar(String id, CategoriaRequest req) {
        Categoria categoria = buscar(id);
        validar(req, Texto.slugify(Texto.limpio(req.name())), id).lanzarSiHay();
        aplicar(categoria, req);
        return Mapeador.aDto(categorias.save(categoria));
    }

    /** No se puede borrar una categoría que todavía tiene productos. */
    @Transactional
    public void eliminar(String id) {
        Categoria categoria = buscar(id);
        long enUso = productos.countByCategoriaId(id);
        if (enUso > 0) {
            throw ApiException.conflicto("No se puede eliminar: tiene " + enUso + " producto(s) asociado(s). Reasígnalos primero.");
        }
        categorias.delete(categoria);
    }

    private Categoria buscar(String id) {
        return categorias.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("La categoría \"" + id + "\" no existe."));
    }

    private Errores validar(CategoriaRequest req, String slug, String idOriginal) {
        Errores e = new Errores()
                .agregar("name", Validador.validarRequerido(req.name(), "El nombre", 40))
                .agregar("description", Validador.validarOpcional(req.description(), "La descripción", 200));
        if (!e.mapa().containsKey("name")) {
            if (slug.isEmpty()) {
                e.agregar("name", "El nombre debe contener letras o números.");
            } else if (categorias.existsByNombreIgnoreCaseAndIdNot(req.name().trim(), idOriginal == null ? "" : idOriginal)) {
                throw nombreRepetido();
            }
        }
        return e;
    }

    private ApiException nombreRepetido() {
        String mensaje = "Ya existe una categoría con ese nombre.";
        return ApiException.conflicto(mensaje, Map.of("name", mensaje));
    }

    private void aplicar(Categoria categoria, CategoriaRequest req) {
        categoria.setNombre(req.name().trim());
        categoria.setIcono(Texto.limpio(req.icon()).isEmpty() ? "📦" : req.icon().trim());
        categoria.setDescripcion(Texto.limpio(req.description()));
    }
}
