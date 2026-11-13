package cl.duoc.ferreteria.model;

/** Estado de una boleta según el resultado del pago. */
public enum EstadoBoleta {
    PAGADA("Pagada"),
    RECHAZADA("Rechazada");

    private final String etiqueta;

    EstadoBoleta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static EstadoBoleta desdeEtiqueta(String texto) {
        for (EstadoBoleta estado : values()) {
            if (estado.etiqueta.equalsIgnoreCase(String.valueOf(texto).trim())) {
                return estado;
            }
        }
        return null;
    }
}
