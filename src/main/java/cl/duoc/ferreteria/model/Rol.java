package cl.duoc.ferreteria.model;

/** Roles del sistema. La etiqueta es el texto que ve el frontend. */
public enum Rol {
    ADMINISTRADOR("Administrador"),
    VENDEDOR("Vendedor"),
    CLIENTE("Cliente");

    private final String etiqueta;

    Rol(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    /** Nombre de la autoridad de Spring Security (por ejemplo ROLE_ADMINISTRADOR). */
    public String autoridad() {
        return "ROLE_" + name();
    }

    /** Convierte "Administrador" (o "ADMINISTRADOR") en el rol; null si no existe. */
    public static Rol desdeEtiqueta(String texto) {
        if (texto == null) {
            return null;
        }
        for (Rol rol : values()) {
            if (rol.etiqueta.equalsIgnoreCase(texto.trim()) || rol.name().equalsIgnoreCase(texto.trim())) {
                return rol;
            }
        }
        return null;
    }
}
