package cl.duoc.ferreteria.service;

import cl.duoc.ferreteria.dto.BoletaDto;
import cl.duoc.ferreteria.dto.CheckoutRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.model.Boleta;
import cl.duoc.ferreteria.model.DetalleBoleta;
import cl.duoc.ferreteria.model.EstadoBoleta;
import cl.duoc.ferreteria.model.Producto;
import cl.duoc.ferreteria.model.Usuario;
import cl.duoc.ferreteria.repository.BoletaRepository;
import cl.duoc.ferreteria.repository.ProductoRepository;
import cl.duoc.ferreteria.repository.UsuarioRepository;
import cl.duoc.ferreteria.service.PasarelaPagoService.ResultadoPago;
import cl.duoc.ferreteria.util.Errores;
import cl.duoc.ferreteria.util.Mapeador;
import cl.duoc.ferreteria.util.Texto;
import cl.duoc.ferreteria.util.Validador;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compra y consulta de boletas. El servidor es quien calcula precios, descuentos, despacho e IVA
 * (el cliente solo envía qué productos quiere), revisa el stock, cobra y descuenta el inventario.
 */
@Service
public class BoletaService {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter PREFIJO = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BoletaRepository boletas;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final PasarelaPagoService pasarela;

    public BoletaService(BoletaRepository boletas, ProductoRepository productos, UsuarioRepository usuarios, PasarelaPagoService pasarela) {
        this.boletas = boletas;
        this.productos = productos;
        this.usuarios = usuarios;
        this.pasarela = pasarela;
    }

    @Transactional(readOnly = true)
    public List<BoletaDto> listar() {
        return boletas.findAllByOrderByFechaDesc().stream().map(Mapeador::aDto).toList();
    }

    @Transactional(readOnly = true)
    public BoletaDto obtener(String numero) {
        return Mapeador.aDto(boletas.findByNumero(numero)
                .orElseThrow(() -> ApiException.noEncontrado("La boleta \"" + numero + "\" no existe.")));
    }

    /**
     * Procesa la compra. Si el pago es rechazado igualmente se guarda la boleta (estado Rechazada)
     * pero no se descuenta stock. @param emailUsuario correo de quien compra, o null si es invitado.
     */
    @Transactional
    public BoletaDto crear(CheckoutRequest req, String emailUsuario) {
        CheckoutRequest.Formulario form = req.form();
        if (form == null) {
            throw ApiException.validacion(Map.of("form", "Faltan los datos del cliente y de la entrega."));
        }
        validarFormulario(form).lanzarSiHay();

        Map<String, Integer> pedidos = agruparItems(req.items());
        List<Producto> encontrados = pedidos.isEmpty() ? List.of() : productos.bloquearPorIds(pedidos.keySet());
        Map<String, Producto> porId = new LinkedHashMap<>();
        encontrados.forEach(p -> porId.put(p.getId(), p));

        // Líneas de la boleta (se ignoran los productos que ya no existen).
        List<DetalleBoleta> lineas = new ArrayList<>();
        int bruto = 0;
        for (Map.Entry<String, Integer> pedido : pedidos.entrySet()) {
            Producto producto = porId.get(pedido.getKey());
            if (producto == null) {
                continue;
            }
            if (pedido.getValue() > producto.getStock()) {
                throw ApiException.validacion(Map.of("cart",
                        "No hay stock suficiente de \"" + producto.getNombre() + "\". Ajusta la cantidad en el carrito."));
            }
            int precioUnitario = Precios.precioEfectivo(producto.getPrecio(), producto.getDescuento());
            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setProducto(producto);
            detalle.setNombreProducto(producto.getNombre());
            detalle.setIcono(producto.getIcono());
            detalle.setCantidad(pedido.getValue());
            detalle.setPrecioUnitario(precioUnitario);
            detalle.setSubtotal(precioUnitario * pedido.getValue());
            lineas.add(detalle);
            bruto += detalle.getSubtotal();
        }
        if (lineas.isEmpty()) {
            throw ApiException.validacion(Map.of("cart", "Tu carrito está vacío."));
        }

        int cuponPorcentaje = Precios.porcentajeCupon(req.couponCode());
        int trasDescuento = bruto - (int) Math.round(bruto * (cuponPorcentaje / 100.0));
        int envio = Precios.costoEnvio(form.deliveryId(), trasDescuento);
        Precios.Totales totales = Precios.calcularTotales(bruto, cuponPorcentaje, envio);

        ResultadoPago pago = pasarela.cobrar(totales.total(), form.paymentMethod());

        Boleta boleta = new Boleta();
        boleta.setNumero(generarNumero(LocalDate.now(ZONA)));
        boleta.setFecha(Instant.now());
        boleta.setEstado(pago.aprobado() ? EstadoBoleta.PAGADA : EstadoBoleta.RECHAZADA);
        boleta.setMotivoRechazo(pago.aprobado() ? null : (pago.motivo() == null ? "Pago rechazado." : pago.motivo()));
        if (emailUsuario != null) {
            Usuario comprador = usuarios.findByEmailIgnoreCase(emailUsuario).orElse(null);
            boleta.setUsuario(comprador);
        }
        boleta.setClienteNombre(form.name().trim());
        boleta.setClienteApellidos(form.lastname().trim());
        boleta.setClienteEmail(form.email().trim().toLowerCase());
        boleta.setCalle(form.street().trim());
        boleta.setDepartamento(Texto.limpio(form.apartment()));
        boleta.setRegion(form.region());
        boleta.setComuna(form.comuna());
        boleta.setIndicaciones(Texto.limpio(form.notes()));
        Precios.OpcionEntrega entrega = Precios.buscarEntrega(form.deliveryId());
        boleta.setEntregaId(entrega.id());
        boleta.setEntregaEtiqueta(entrega.etiqueta());
        boleta.setCostoEnvio(totales.envio());
        boleta.setMetodoPago(form.paymentMethod());
        if (cuponPorcentaje > 0) {
            boleta.setCuponCodigo(req.couponCode().trim().toUpperCase());
        }
        boleta.setCuponPorcentaje(cuponPorcentaje);
        boleta.setMontoBruto(totales.bruto());
        boleta.setMontoDescuento(totales.descuento());
        boleta.setMontoNeto(totales.neto());
        boleta.setMontoIva(totales.iva());
        boleta.setMontoTotal(totales.total());
        lineas.forEach(boleta::agregarDetalle);

        // El stock solo baja cuando el pago fue aprobado.
        if (pago.aprobado()) {
            lineas.forEach(d -> d.getProducto().setStock(Math.max(0, d.getProducto().getStock() - d.getCantidad())));
        }
        return Mapeador.aDto(boletas.save(boleta));
    }

    /** Número de boleta con formato AAAAMMDD-NNN (NNN se reinicia cada día). */
    String generarNumero(LocalDate fecha) {
        String prefijo = fecha.format(PREFIJO);
        int mayor = boletas.findByNumeroStartingWith(prefijo + "-").stream()
                .map(b -> b.getNumero().substring(prefijo.length() + 1))
                .mapToInt(sufijo -> {
                    try {
                        return Integer.parseInt(sufijo);
                    } catch (NumberFormatException ex) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        return String.format("%s-%03d", prefijo, mayor + 1);
    }

    private Map<String, Integer> agruparItems(List<CheckoutRequest.Item> items) {
        Map<String, Integer> pedidos = new LinkedHashMap<>();
        if (items == null) {
            return pedidos;
        }
        for (CheckoutRequest.Item item : items) {
            if (item == null || item.id() == null || item.id().isBlank()) {
                continue;
            }
            int cantidad = item.qty() == null ? 0 : item.qty();
            if (cantidad <= 0) {
                throw ApiException.validacion(Map.of("cart", "Las cantidades deben ser mayores a 0."));
            }
            pedidos.merge(item.id().trim(), cantidad, Integer::sum);
        }
        return pedidos;
    }

    private Errores validarFormulario(CheckoutRequest.Formulario f) {
        Errores e = new Errores()
                .agregar("name", Validador.validarRequerido(f.name(), "El nombre", 50))
                .agregar("lastname", Validador.validarRequerido(f.lastname(), "Los apellidos", 100))
                .agregar("email", Validador.validarEmail(f.email()))
                .agregar("street", Validador.validarRequerido(f.street(), "La calle", 300))
                .agregar("apartment", Validador.validarOpcional(f.apartment(), "El departamento", 50))
                .agregar("region", Validador.validarRegionComuna(f.region(), f.comuna()))
                .agregar("notes", Validador.validarOpcional(f.notes(), "Las indicaciones", 500));
        if (Precios.buscarEntrega(f.deliveryId()) == null) {
            e.agregar("deliveryId", "Selecciona una forma de entrega.");
        }
        if (f.paymentMethod() == null || !Precios.METODOS_PAGO.contains(f.paymentMethod())) {
            e.agregar("paymentMethod", "Selecciona un método de pago.");
        }
        return e;
    }
}
