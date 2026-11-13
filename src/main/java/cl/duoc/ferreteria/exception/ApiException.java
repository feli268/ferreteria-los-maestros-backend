package cl.duoc.ferreteria.exception;

import java.util.Collections;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Error de negocio con el código HTTP que debe recibir el cliente. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final transient Map<String, String> errores;

    public ApiException(HttpStatus status, String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.status = status;
        this.errores = errores == null ? Collections.emptyMap() : errores;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Map<String, String> getErrores() {
        return errores;
    }

    /** 404: el recurso pedido no existe. */
    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, mensaje, null);
    }

    /** 409: la operación choca con el estado actual (duplicados, registros relacionados...). */
    public static ApiException conflicto(String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, mensaje, null);
    }

    /** 409 con el campo que causa el conflicto (por ejemplo, un código ya usado). */
    public static ApiException conflicto(String mensaje, Map<String, String> errores) {
        return new ApiException(HttpStatus.CONFLICT, mensaje, errores);
    }

    /** 400: solicitud inválida sin detalle por campo. */
    public static ApiException solicitudInvalida(String mensaje) {
        return new ApiException(HttpStatus.BAD_REQUEST, mensaje, null);
    }

    /** 400: uno o más campos no cumplen las reglas (campo -> mensaje). */
    public static ApiException validacion(Map<String, String> errores) {
        return new ApiException(HttpStatus.BAD_REQUEST, "Hay datos inválidos en la solicitud.", errores);
    }

    /** 401: credenciales incorrectas o token ausente. */
    public static ApiException noAutenticado(String mensaje) {
        return new ApiException(HttpStatus.UNAUTHORIZED, mensaje, null);
    }
}
