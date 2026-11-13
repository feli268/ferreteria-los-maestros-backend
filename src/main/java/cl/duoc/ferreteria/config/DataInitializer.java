package cl.duoc.ferreteria.config;

import cl.duoc.ferreteria.dto.BoletaDto;
import cl.duoc.ferreteria.dto.CategoriaDto;
import cl.duoc.ferreteria.dto.ProductoDto;
import cl.duoc.ferreteria.model.Boleta;
import cl.duoc.ferreteria.model.Categoria;
import cl.duoc.ferreteria.model.DetalleBoleta;
import cl.duoc.ferreteria.model.EstadoBoleta;
import cl.duoc.ferreteria.model.Producto;
import cl.duoc.ferreteria.model.Rol;
import cl.duoc.ferreteria.model.Usuario;
import cl.duoc.ferreteria.repository.BoletaRepository;
import cl.duoc.ferreteria.repository.CategoriaRepository;
import cl.duoc.ferreteria.repository.ProductoRepository;
import cl.duoc.ferreteria.repository.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los datos de ejemplo (seed/datos-iniciales.json) cuando las tablas están vacías.
 * Las contraseñas del archivo son de demostración: se guardan con hash BCrypt.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    record SeedUsuario(String run, String name, String lastname, String email, String password, String role,
                       String region, String comuna, String address) {
    }

    record Seed(List<CategoriaDto> categories, List<ProductoDto> products, List<SeedUsuario> users, List<BoletaDto> orders) {
    }

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final BoletaRepository boletas;
    private final PasswordEncoder encoder;
    private final ObjectMapper mapper;
    private final Resource archivo;

    public DataInitializer(CategoriaRepository categorias, ProductoRepository productos, UsuarioRepository usuarios,
                           BoletaRepository boletas, PasswordEncoder encoder, ObjectMapper mapper,
                           @Value("classpath:seed/datos-iniciales.json") Resource archivo) {
        this.categorias = categorias;
        this.productos = productos;
        this.usuarios = usuarios;
        this.boletas = boletas;
        this.encoder = encoder;
        this.mapper = mapper;
        this.archivo = archivo;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        Seed seed;
        try (InputStream in = archivo.getInputStream()) {
            seed = mapper.readValue(in, Seed.class);
        }
        if (categorias.count() == 0) {
            cargarCatalogo(seed);
        }
        if (usuarios.count() == 0) {
            cargarUsuarios(seed);
        }
        if (boletas.count() == 0) {
            cargarBoletas(seed);
        }
        log.info("Datos iniciales listos: {} categorías, {} productos, {} usuarios, {} boletas.",
                categorias.count(), productos.count(), usuarios.count(), boletas.count());
    }

    private void cargarCatalogo(Seed seed) {
        int orden = 1;
        for (CategoriaDto dto : seed.categories()) {
            Categoria c = new Categoria();
            c.setId(dto.id());
            c.setNombre(dto.name());
            c.setIcono(dto.icon());
            c.setDescripcion(dto.description());
            c.setOrden(orden++);
            categorias.save(c);
        }
        orden = 1;
        for (ProductoDto dto : seed.products()) {
            Producto p = new Producto();
            p.setId(dto.id());
            p.setNombre(dto.name());
            p.setCategoria(categorias.findById(dto.categoryId()).orElseThrow());
            p.setSubcategoria(dto.subcategory());
            p.setMarca(dto.brand());
            p.setPrecio(dto.price());
            p.setDescuento(dto.discountPercent());
            p.setStock(dto.stock());
            p.setStockCritico(dto.criticalStock());
            p.setIcono(dto.icon());
            p.setDescripcion(dto.description());
            p.setOrden(orden++);
            productos.save(p);
        }
    }

    private void cargarUsuarios(Seed seed) {
        for (SeedUsuario dto : seed.users()) {
            Usuario u = new Usuario();
            u.setRun(dto.run());
            u.setNombre(dto.name());
            u.setApellidos(dto.lastname());
            u.setEmail(dto.email().toLowerCase());
            u.setPassword(encoder.encode(dto.password()));
            u.setRol(Rol.desdeEtiqueta(dto.role()));
            u.setRegion(dto.region());
            u.setComuna(dto.comuna());
            u.setDireccion(dto.address());
            usuarios.save(u);
        }
    }

    private void cargarBoletas(Seed seed) {
        for (BoletaDto dto : seed.orders()) {
            Boleta b = new Boleta();
            b.setNumero(dto.number());
            b.setFecha(dto.createdAt());
            b.setEstado(EstadoBoleta.desdeEtiqueta(dto.status()));
            b.setMotivoRechazo(dto.failureReason());
            if (dto.userRun() != null) {
                b.setUsuario(usuarios.findById(dto.userRun()).orElse(null));
            }
            b.setClienteNombre(dto.customer().name());
            b.setClienteApellidos(dto.customer().lastname());
            b.setClienteEmail(dto.customer().email());
            b.setCalle(dto.address().street());
            b.setDepartamento(dto.address().apartment());
            b.setRegion(dto.address().region());
            b.setComuna(dto.address().comuna());
            b.setIndicaciones(dto.address().notes());
            b.setEntregaId(dto.delivery().id());
            b.setEntregaEtiqueta(dto.delivery().label());
            b.setCostoEnvio(dto.delivery().cost());
            b.setMetodoPago(dto.paymentMethod());
            if (dto.coupon() != null) {
                b.setCuponCodigo(dto.coupon().code());
                b.setCuponPorcentaje(dto.coupon().percent());
            }
            b.setMontoBruto(dto.totals().gross());
            b.setMontoDescuento(dto.totals().discount());
            b.setMontoNeto(dto.totals().net());
            b.setMontoIva(dto.totals().iva());
            b.setMontoTotal(dto.totals().total());
            for (BoletaDto.Linea linea : dto.items()) {
                DetalleBoleta d = new DetalleBoleta();
                d.setProducto(productos.findById(linea.productId()).orElseThrow());
                d.setNombreProducto(linea.name());
                d.setIcono(linea.icon());
                d.setCantidad(linea.quantity());
                d.setPrecioUnitario(linea.unitPrice());
                d.setSubtotal(linea.subtotal());
                b.agregarDetalle(d);
            }
            boletas.save(b);
        }
    }
}
