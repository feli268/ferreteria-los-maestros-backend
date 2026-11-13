package cl.duoc.ferreteria.dto;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import org.springframework.http.HttpStatus;

/** Formato único de error: { status, error, message, errors, path, timestamp }. */
public record ErrorResponse(int status, String error, String message, Map<String, String> errors, String path, String timestamp) {

    public static ErrorResponse de(HttpStatus status, String mensaje, Map<String, String> errores, String ruta) {
        return new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                errores == null ? Collections.emptyMap() : errores,
                ruta,
                Instant.now().toString());
    }
}
