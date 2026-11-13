package cl.duoc.ferreteria.util;

import java.text.Normalizer;
import java.util.Locale;

public final class Texto {

    private Texto() {
    }

    /** "Mat. Construcción" -> "mat-construccion" (igual que el slugify del frontend). */
    public static String slugify(String texto) {
        String base = Normalizer.normalize(String.valueOf(texto), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return base;
    }

    /** Recorta espacios; null se convierte en cadena vacía. */
    public static String limpio(String texto) {
        return texto == null ? "" : texto.trim();
    }
}
