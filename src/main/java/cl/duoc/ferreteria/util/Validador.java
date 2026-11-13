package cl.duoc.ferreteria.util;

import cl.duoc.ferreteria.model.Rol;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reglas de validación de datos (las mismas del frontend). Cada método devuelve el
 * mensaje de error, o null si el dato es válido.
 */
public final class Validador {

    private static final Set<String> DOMINIOS_PERMITIDOS = Set.of("duoc.cl", "profesor.duoc.cl", "gmail.com");

    private Validador() {
    }

    /** Quita puntos y guion y pasa a mayúscula: "12.345.678-k" -> "12345678K". */
    public static String limpiarRun(String run) {
        return run == null ? "" : run.trim().toUpperCase(Locale.ROOT).replace(".", "").replace("-", "");
    }

    /** Dígito verificador (módulo 11) de la parte numérica de un RUN. */
    public static String calcularDv(String cuerpo) {
        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplo;
            multiplo = multiplo < 7 ? multiplo + 1 : 2;
        }
        int dv = 11 - (suma % 11);
        if (dv == 11) {
            return "0";
        }
        if (dv == 10) {
            return "K";
        }
        return String.valueOf(dv);
    }

    public static String validarRun(String run) {
        if (run == null || run.trim().isEmpty()) {
            return "El RUN es obligatorio.";
        }
        String limpio = limpiarRun(run);
        if (limpio.length() < 7 || limpio.length() > 9) {
            return "El RUN debe tener entre 7 y 9 caracteres (sin puntos ni guion).";
        }
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        String dv = limpio.substring(limpio.length() - 1);
        if (!cuerpo.matches("\\d+")) {
            return "El cuerpo del RUN debe contener solo dígitos.";
        }
        String esperado = calcularDv(cuerpo);
        if (!dv.equals(esperado)) {
            return "Dígito verificador inválido para el RUN " + cuerpo + ". Esperado: " + esperado + ".";
        }
        return null;
    }

    public static String validarEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "El correo es obligatorio.";
        }
        String valor = email.trim();
        if (valor.length() > 100) {
            return "Máximo 100 caracteres permitidos.";
        }
        if (!valor.matches("^[^\\s@]+@([^\\s@]+\\.[^\\s@]+)$")) {
            return "Formato de correo electrónico inválido.";
        }
        String dominio = valor.toLowerCase(Locale.ROOT).split("@")[1];
        if (!DOMINIOS_PERMITIDOS.contains(dominio)) {
            return "Solo se permiten correos @duoc.cl, @profesor.duoc.cl o @gmail.com.";
        }
        return null;
    }

    public static String validarPassword(String password) {
        if (password == null || password.isEmpty()) {
            return "La contraseña es obligatoria.";
        }
        if (password.length() < 4 || password.length() > 10) {
            return "La contraseña debe tener entre 4 y 10 caracteres.";
        }
        return null;
    }

    /** Solo se compara cuando la confirmación viene en la solicitud. */
    public static String validarConfirmacion(String password, String confirmacion) {
        if (confirmacion != null && !confirmacion.equals(password)) {
            return "Las contraseñas no coinciden.";
        }
        return null;
    }

    public static String validarRequerido(String valor, String etiqueta, int max) {
        String texto = Texto.limpio(valor);
        if (texto.isEmpty()) {
            return etiqueta + " es obligatorio.";
        }
        if (texto.length() > max) {
            return etiqueta + ": máximo " + max + " caracteres.";
        }
        return null;
    }

    public static String validarOpcional(String valor, String etiqueta, int max) {
        if (Texto.limpio(valor).length() > max) {
            return etiqueta + ": máximo " + max + " caracteres.";
        }
        return null;
    }

    public static String validarRegionComuna(String region, String comuna) {
        if (region == null || region.isEmpty()) {
            return "Selecciona una región.";
        }
        List<String> comunas = CatalogoRegiones.todas().get(region);
        if (comunas == null) {
            return "Región no válida.";
        }
        if (comuna == null || comuna.isEmpty()) {
            return "Selecciona una comuna.";
        }
        if (!comunas.contains(comuna)) {
            return "La comuna no pertenece a la región.";
        }
        return null;
    }

    /** Entero mayor o igual a 0 (el peso chileno no tiene decimales). */
    public static String validarEnteroNoNegativo(Integer valor, String etiqueta) {
        if (valor == null) {
            return etiqueta + " es obligatorio.";
        }
        if (valor < 0) {
            return etiqueta + " debe ser mayor o igual a 0.";
        }
        return null;
    }

    public static String validarDescuento(Integer valor) {
        if (valor == null) {
            return null; // opcional: se asume 0
        }
        if (valor < 0) {
            return "El descuento debe ser mayor o igual a 0.";
        }
        if (valor > 90) {
            return "El descuento no puede superar el 90%.";
        }
        return null;
    }

    public static String validarCodigoProducto(String codigo) {
        String texto = Texto.limpio(codigo);
        if (texto.length() < 3) {
            return "El código es obligatorio (mínimo 3 caracteres).";
        }
        if (texto.length() > 12) {
            return "El código admite como máximo 12 caracteres.";
        }
        if (!texto.matches("^[A-Za-z0-9-]+$")) {
            return "El código solo admite letras, números y guion.";
        }
        return null;
    }

    public static String validarRol(String rol) {
        return Rol.desdeEtiqueta(rol) == null ? "Selecciona un rol válido." : null;
    }
}
