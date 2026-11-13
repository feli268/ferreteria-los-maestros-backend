package cl.duoc.ferreteria.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Regiones y comunas admitidas (mismo catálogo que usa el frontend). */
public final class CatalogoRegiones {

    private static final Map<String, List<String>> REGIONES = new LinkedHashMap<>();

    static {
        REGIONES.put("Región de Coquimbo", List.of("La Serena", "Coquimbo", "Ovalle", "Vicuña", "Illapel"));
        REGIONES.put("Región Metropolitana de Santiago", List.of("Santiago", "Providencia", "Las Condes", "Maipú", "Puente Alto", "Ñuñoa"));
        REGIONES.put("Región de Valparaíso", List.of("Valparaíso", "Viña del Mar", "Quilpué", "Villa Alemana", "Quillota"));
        REGIONES.put("Región del Biobío", List.of("Concepción", "Talcahuano", "San Pedro de la Paz", "Chiguayante", "Los Ángeles"));
    }

    private CatalogoRegiones() {
    }

    public static Map<String, List<String>> todas() {
        return REGIONES;
    }
}
