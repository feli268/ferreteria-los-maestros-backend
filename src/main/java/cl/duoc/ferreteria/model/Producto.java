package cl.duoc.ferreteria.model;

import jakarta.persistence.*;

/** Tabla PRODUCTO: artículo del catálogo. Cada producto pertenece a una categoría. */
@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @Column(name = "id", length = 12, nullable = false)
    private String id;

    @Column(name = "nombre", length = 100, nullable = false)
    private String nombre;

    @Column(name = "subcategoria", length = 60)
    private String subcategoria;

    @Column(name = "marca", length = 60)
    private String marca;

    @Column(name = "precio", nullable = false)
    private int precio;

    @Column(name = "descuento_porcentaje", nullable = false)
    private int descuento;

    @Column(name = "stock", nullable = false)
    private int stock;

    @Column(name = "stock_critico", nullable = false)
    private int stockCritico;

    @Column(name = "icono", length = 16)
    private String icono;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "orden", nullable = false)
    private int orden;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    public Producto() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getSubcategoria() { return subcategoria; }
    public void setSubcategoria(String subcategoria) { this.subcategoria = subcategoria; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public int getPrecio() { return precio; }
    public void setPrecio(int precio) { this.precio = precio; }

    public int getDescuento() { return descuento; }
    public void setDescuento(int descuento) { this.descuento = descuento; }

    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }

    public int getStockCritico() { return stockCritico; }
    public void setStockCritico(int stockCritico) { this.stockCritico = stockCritico; }

    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

}
