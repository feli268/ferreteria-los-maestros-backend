package cl.duoc.ferreteria.util;

import cl.duoc.ferreteria.dto.BoletaDto;
import cl.duoc.ferreteria.dto.CategoriaDto;
import cl.duoc.ferreteria.dto.ProductoDto;
import cl.duoc.ferreteria.dto.UsuarioDto;
import cl.duoc.ferreteria.model.Boleta;
import cl.duoc.ferreteria.model.Categoria;
import cl.duoc.ferreteria.model.DetalleBoleta;
import cl.duoc.ferreteria.model.Producto;
import cl.duoc.ferreteria.model.Usuario;
import java.util.List;

/** Convierte entidades de la base de datos en los DTO que se envían por la API. */
public final class Mapeador {

    private Mapeador() {
    }

    public static CategoriaDto aDto(Categoria c) {
        return new CategoriaDto(c.getId(), c.getNombre(), c.getIcono(), c.getDescripcion());
    }

    public static ProductoDto aDto(Producto p) {
        return new ProductoDto(
                p.getId(),
                p.getNombre(),
                p.getCategoria().getId(),
                p.getSubcategoria(),
                p.getMarca(),
                p.getPrecio(),
                p.getDescuento(),
                p.getStock(),
                p.getStockCritico(),
                p.getIcono(),
                p.getDescripcion());
    }

    public static UsuarioDto aDto(Usuario u) {
        return new UsuarioDto(
                u.getRun(),
                u.getNombre(),
                u.getApellidos(),
                u.getEmail(),
                u.getRol().getEtiqueta(),
                u.getRegion(),
                u.getComuna(),
                u.getDireccion());
    }

    public static BoletaDto aDto(Boleta b) {
        List<BoletaDto.Linea> lineas = b.getDetalles().stream().map(Mapeador::aLinea).toList();
        BoletaDto.Cupon cupon = b.getCuponCodigo() == null
                ? null
                : new BoletaDto.Cupon(b.getCuponCodigo(), b.getCuponPorcentaje());
        return new BoletaDto(
                b.getNumero(),
                b.getFecha(),
                b.getEstado().getEtiqueta(),
                b.getMotivoRechazo(),
                b.getUsuario() == null ? null : b.getUsuario().getRun(),
                new BoletaDto.Cliente(b.getClienteNombre(), b.getClienteApellidos(), b.getClienteEmail()),
                new BoletaDto.Direccion(b.getCalle(), Texto.limpio(b.getDepartamento()), b.getRegion(), b.getComuna(), Texto.limpio(b.getIndicaciones())),
                new BoletaDto.Entrega(b.getEntregaId(), b.getEntregaEtiqueta(), b.getCostoEnvio()),
                b.getMetodoPago(),
                cupon,
                lineas,
                new BoletaDto.Totales(
                        b.getMontoBruto(),
                        b.getMontoDescuento(),
                        b.getMontoBruto() - b.getMontoDescuento(),
                        b.getCostoEnvio(),
                        b.getMontoNeto(),
                        b.getMontoIva(),
                        b.getMontoTotal()));
    }

    private static BoletaDto.Linea aLinea(DetalleBoleta d) {
        return new BoletaDto.Linea(
                d.getProducto().getId(),
                d.getNombreProducto(),
                d.getIcono(),
                d.getProducto().getCategoria().getId(),
                d.getCantidad(),
                d.getPrecioUnitario(),
                d.getSubtotal());
    }
}
