package cl.duoc.ferreteria.model;

import jakarta.persistence.*;

/** Tabla CATEGORIA: agrupa los productos de la tienda. */
@Entity
@Table(name = "categoria")
public class Categoria {

    @Id
    @Column(name = "id", length = 50, nullable = false)
    private String id;

    @Column(name = "nombre", length = 40, nullable = false, unique = true)
    private String nombre;

    @Column(name = "icono", length = 16)
    private String icono;

    @Column(name = "descripcion", length = 200)
    private String descripcion;

    @Column(name = "orden", nullable = false)
    private int orden;

    public Categoria() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getIcono() { return icono; }
    public void setIcono(String icono) { this.icono = icono; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getOrden() { return orden; }
    public void setOrden(int orden) { this.orden = orden; }

}
