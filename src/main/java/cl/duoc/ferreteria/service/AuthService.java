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

/** Inicio de sesión: valida las credenciales y entrega un token JWT. */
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

        return new AuthResponse(jwt.generar(usuario), "Bearer", jwt.getExpiracionSegundos(), Mapeador.aDto(usuario));
    }
}
