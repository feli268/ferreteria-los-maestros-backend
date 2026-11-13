package cl.duoc.ferreteria.util;

import cl.duoc.ferreteria.exception.ApiException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Acumula mensajes de error por campo y los convierte en una respuesta 400. */
public class Errores {

    private final Map<String, String> mapa = new LinkedHashMap<>();

    /** Agrega el mensaje solo si no es null (los validadores devuelven null cuando todo está bien). */
    public Errores agregar(String campo, String mensaje) {
        if (mensaje != null) {
            mapa.put(campo, mensaje);
        }
        return this;
    }

    public boolean hay() {
        return !mapa.isEmpty();
    }

    public Map<String, String> mapa() {
        return mapa;
    }

    public void lanzarSiHay() {
        if (hay()) {
            throw ApiException.validacion(mapa);
        }
    }
}
