package cl.duoc.ferreteria.service;

import cl.duoc.ferreteria.dto.AuthResponse;
import cl.duoc.ferreteria.dto.LoginRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.model.Usuario;
import cl.duoc.ferreteria.repository.UsuarioRepository;
import cl.duoc.ferreteria.security.JwtService;
import cl.duoc.ferreteria.util.Errores;
import cl.duoc.ferreteria.util.Mapeador;
import cl.duoc.ferreteria.util.Validador;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inicio de sesión y renovación: valida las credenciales y entrega (o renueva) un token JWT. */
@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        new Errores()
                .agregar("email", Validador.validarEmail(req.email()))
                .agregar("password", Validador.validarPassword(req.password()))
                .lanzarSiHay();

        Usuario usuario = usuarios.findByEmailIgnoreCase(req.email().trim())
                .filter(u -> encoder.matches(req.password(), u.getPassword()))
                .orElseThrow(() -> ApiException.noAutenticado("Correo o contraseña incorrectos."));

        return respuesta(usuario);
    }

    /**
     * Renueva la sesión: el filtro JWT ya comprobó que el token actual es válido y vigente,
     * así que aquí solo se entrega uno nuevo con la expiración reiniciada y el rol actual
     * del usuario en la base de datos. Un token vencido o inválido nunca llega hasta aquí (401).
     */
    @Transactional(readOnly = true)
    public AuthResponse renovar(String email) {
        Usuario usuario = usuarios.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.noAutenticado("Tu sesión ya no es válida. Inicia sesión nuevamente."));
        return respuesta(usuario);
    }

    private AuthResponse respuesta(Usuario usuario) {
        return new AuthResponse(jwt.generar(usuario), "Bearer", jwt.getExpiracionSegundos(), Mapeador.aDto(usuario));
    }
}
