package cl.duoc.ferreteria.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Tabla BOLETA: compra realizada en la tienda (pagada o rechazada). El usuario es opcional (compra como invitado). */
@Entity
@Table(name = "boleta")
public class Boleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", length = 20, nullable = false, unique = true)
    private String numero;

    @Column(name = "fecha", nullable = false)
    private Instant fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", length = 20, nullable = false)
    private EstadoBoleta estado;

    @Column(name = "motivo_rechazo", length = 200)
    private String motivoRechazo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_run")
    private Usuario usuario;

    @Column(name = "cliente_nombre", length = 50, nullable = false)
    private String clienteNombre;

    @Column(name = "cliente_apellidos", length = 100, nullable = false)
    private String clienteApellidos;

    @Column(name = "cliente_email", length = 100, nullable = false)
    private String clienteEmail;

    @Column(name = "calle", length = 300, nullable = false)
    private String calle;

    @Column(name = "departamento", length = 50)
    private String departamento;

    @Column(name = "region", length = 60, nullable = false)
    private String region;

    @Column(name = "comuna", length = 60, nullable = false)
    private String comuna;

    @Column(name = "indicaciones", length = 500)
    private String indicaciones;

    @Column(name = "entrega_id", length = 20, nullable = false)
    private String entregaId;

    @Column(name = "entrega_etiqueta", length = 60, nullable = false)
    private String entregaEtiqueta;

    @Column(name = "costo_envio", nullable = false)
    private int costoEnvio;

    @Column(name = "metodo_pago", length = 30, nullable = false)
    private String metodoPago;

    @Column(name = "cupon_codigo", length = 30)
    private String cuponCodigo;

    @Column(name = "cupon_porcentaje", nullable = false)
    private int cuponPorcentaje;

    @Column(name = "monto_bruto", nullable = false)
    private int montoBruto;

    @Column(name = "monto_descuento", nullable = false)
    private int montoDescuento;

    @Column(name = "monto_neto", nullable = false)
    private int montoNeto;

    @Column(name = "monto_iva", nullable = false)
    private int montoIva;

    @Column(name = "monto_total", nullable = false)
    private int montoTotal;

    @OneToMany(mappedBy = "boleta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<DetalleBoleta> detalles = new ArrayList<>();

    public Boleta() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public Instant getFecha() { return fecha; }
    public void setFecha(Instant fecha) { this.fecha = fecha; }

    public EstadoBoleta getEstado() { return estado; }
    public void setEstado(EstadoBoleta estado) { this.estado = estado; }

    public String getMotivoRechazo() { return motivoRechazo; }
    public void setMotivoRechazo(String motivoRechazo) { this.motivoRechazo = motivoRechazo; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getClienteNombre() { return clienteNombre; }
    public void setClienteNombre(String clienteNombre) { this.clienteNombre = clienteNombre; }

    public String getClienteApellidos() { return clienteApellidos; }
    public void setClienteApellidos(String clienteApellidos) { this.clienteApellidos = clienteApellidos; }

    public String getClienteEmail() { return clienteEmail; }
    public void setClienteEmail(String clienteEmail) { this.clienteEmail = clienteEmail; }

    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }

    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }

    public String getEntregaId() { return entregaId; }
    public void setEntregaId(String entregaId) { this.entregaId = entregaId; }

    public String getEntregaEtiqueta() { return entregaEtiqueta; }
    public void setEntregaEtiqueta(String entregaEtiqueta) { this.entregaEtiqueta = entregaEtiqueta; }

    public int getCostoEnvio() { return costoEnvio; }
    public void setCostoEnvio(int costoEnvio) { this.costoEnvio = costoEnvio; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getCuponCodigo() { return cuponCodigo; }
    public void setCuponCodigo(String cuponCodigo) { this.cuponCodigo = cuponCodigo; }

    public int getCuponPorcentaje() { return cuponPorcentaje; }
    public void setCuponPorcentaje(int cuponPorcentaje) { this.cuponPorcentaje = cuponPorcentaje; }

    public int getMontoBruto() { return montoBruto; }
    public void setMontoBruto(int montoBruto) { this.montoBruto = montoBruto; }

    public int getMontoDescuento() { return montoDescuento; }
    public void setMontoDescuento(int montoDescuento) { this.montoDescuento = montoDescuento; }

    public int getMontoNeto() { return montoNeto; }
    public void setMontoNeto(int montoNeto) { this.montoNeto = montoNeto; }

    public int getMontoIva() { return montoIva; }
    public void setMontoIva(int montoIva) { this.montoIva = montoIva; }

    public int getMontoTotal() { return montoTotal; }
    public void setMontoTotal(int montoTotal) { this.montoTotal = montoTotal; }

    public List<DetalleBoleta> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleBoleta> detalles) { this.detalles = detalles; }

    /** Agrega una línea de detalle y la enlaza con esta boleta. */
    public void agregarDetalle(DetalleBoleta detalle) {
        detalle.setBoleta(this);
        detalles.add(detalle);
    }

}
