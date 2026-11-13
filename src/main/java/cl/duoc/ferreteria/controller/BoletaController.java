package cl.duoc.ferreteria.controller;

import cl.duoc.ferreteria.dto.BoletaDto;
import cl.duoc.ferreteria.dto.CheckoutRequest;
import cl.duoc.ferreteria.security.UsuarioActual;
import cl.duoc.ferreteria.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas (órdenes)", description = "Comprar es público; ver las órdenes es solo para Administrador y Vendedor")
public class BoletaController {

    private final BoletaService boletas;

    public BoletaController(BoletaService boletas) {
        this.boletas = boletas;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Realizar una compra",
            description = "Calcula precios, cupón, despacho e IVA, revisa el stock, cobra con la pasarela simulada y descuenta el inventario. "
                    + "Si el pago es rechazado igualmente responde 201 con la boleta en estado Rechazada. "
                    + "Con token, la boleta queda asociada al usuario; sin token, es una compra de invitado.")
    public BoletaDto comprar(@RequestBody CheckoutRequest req) {
        return boletas.crear(req, UsuarioActual.email());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    @Operation(summary = "Listar boletas (Administrador y Vendedor)")
    public List<BoletaDto> listar() {
        return boletas.listar();
    }

    @GetMapping("/{numero}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    @Operation(summary = "Detalle de una boleta por número (Administrador y Vendedor)")
    public BoletaDto obtener(@PathVariable String numero) {
        return boletas.obtener(numero);
    }
}
