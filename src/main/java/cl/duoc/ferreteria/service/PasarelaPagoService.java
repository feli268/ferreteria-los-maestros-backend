package cl.duoc.ferreteria.service;

import org.springframework.stereotype.Service;

/**
 * Pasarela de pago SIMULADA. En un sistema real aquí se llamaría a Webpay u otro proveedor.
 * La tarjeta de prueba "tarjeta-rechazada" siempre es rechazada.
 */
@Service
public class PasarelaPagoService {

    public record ResultadoPago(boolean aprobado, String transaccion, String motivo) {
    }

    public ResultadoPago cobrar(int monto, String metodo) {
        if (monto <= 0) {
            return new ResultadoPago(false, null, "El monto a pagar no es válido.");
        }
        if ("tarjeta-rechazada".equals(metodo)) {
            return new ResultadoPago(false, null, "Pago rechazado por el emisor de la tarjeta (simulación).");
        }
        return new ResultadoPago(true, "TX-" + Long.toString(System.currentTimeMillis(), 36).toUpperCase(), null);
    }
}
