package cl.duoc.ferreteria.service;

import cl.duoc.ferreteria.dto.UsuarioDto;
import cl.duoc.ferreteria.dto.UsuarioRequest;
import cl.duoc.ferreteria.exception.ApiException;
import cl.duoc.ferreteria.model.Rol;
import cl.duoc.ferreteria.model.Usuario;
import cl.duoc.ferreteria.repository.BoletaRepository;
import cl.duoc.ferreteria.repository.UsuarioRepository;
import cl.duoc.ferreteria.util.Errores;
import cl.duoc.ferreteria.util.Mapeador;
import cl.duoc.ferreteria.util.Texto;
import cl.duoc.ferreteria.util.Validador;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de negocio de usuarios: registro público, mantenedor del administrador y perfil propio. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final BoletaRepository boletas;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, BoletaRepository boletas, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.boletas = boletas;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar() {
        return usuarios.findAllByOrderByApellidosAscNombreAsc().stream().map(Mapeador::aDto).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDto obtener(String run) {
        return Mapeador.aDto(buscar(Validador.limpiarRun(run)));
    }

    @Transactional(readOnly = true)
    public UsuarioDto obtenerPorEmail(String email) {
        return Mapeador.aDto(buscarPorEmail(email));
    }

    /** Registro público: siempre crea un Cliente, aunque la solicitud pida otro rol. */
    @Transactional
    public UsuarioDto registrar(UsuarioRequest req) {
        return crearUsuario(req, Rol.CLIENTE);
    }

    /** Alta desde el mantenedor (solo Administrador): permite elegir el rol. */
    @Transactional
    public UsuarioDto crear(UsuarioRequest req) {
        Rol rol = Rol.desdeEtiqueta(req.role());
        if (rol == null) {
            Errores e = validarFormulario(req, true);
            e.agregar("role", "Selecciona un rol válido.");
            e.lanzarSiHay();
        }
        return crearUsuario(req, rol);
    }

    /** Edición desde el mantenedor (solo Administrador). El rol es opcional. */
    @Transactional
    public UsuarioDto actualizar(String run, UsuarioRequest req) {
        Usuario usuario = buscar(Validador.limpiarRun(run));
        return actualizarUsuario(usuario, req, true);
    }

    /** Edición del propio perfil: nunca cambia el rol. */
    @Transactional
    public UsuarioDto actualizarPerfil(String emailActor, UsuarioRequest req) {
        return actualizarUsuario(buscarPorEmail(emailActor), req, false);
    }

    /** No se puede eliminar al último administrador ni a quien tiene la sesión abierta. */
    @Transactional
    public void eliminar(String run, String emailActor) {
        Usuario usuario = buscar(Validador.limpiarRun(run));
        Usuario actor = usuarios.findByEmailIgnoreCase(String.valueOf(emailActor)).orElse(null);
        if (actor != null && actor.getRun().equals(usuario.getRun())) {
            throw ApiException.conflicto("No puedes eliminar tu propio usuario mientras tienes la sesión abierta.");
        }
        if (usuario.getRol() == Rol.ADMINISTRADOR && usuarios.countByRol(Rol.ADMINISTRADOR) <= 1) {
            throw ApiException.conflicto("Debe existir al menos un administrador.");
        }
        boletas.desvincularUsuario(usuario.getRun());
        usuarios.delete(usuario);
    }

    // ---------------------------------------------------------------- internos

    private UsuarioDto crearUsuario(UsuarioRequest req, Rol rol) {
        validarFormulario(req, true).lanzarSiHay();
        String run = Validador.limpiarRun(req.run());
        if (usuarios.existsById(run)) {
            String mensaje = "Ya existe un usuario registrado con este RUN.";
            throw ApiException.conflicto(mensaje, Map.of("run", mensaje));
        }
        verificarCorreoLibre(req.email(), run);
        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setRol(rol);
        usuario.setPassword(encoder.encode(req.password()));
        copiarDatos(usuario, req);
        return Mapeador.aDto(usuarios.save(usuario));
    }

    private UsuarioDto actualizarUsuario(Usuario usuario, UsuarioRequest req, boolean permitirRol) {
        Errores e = validarFormulario(req, false);
        Rol nuevoRol = null;
        if (permitirRol && req.role() != null) {
            nuevoRol = Rol.desdeEtiqueta(req.role());
            if (nuevoRol == null) {
                e.agregar("role", "Selecciona un rol válido.");
            } else if (usuario.getRol() == Rol.ADMINISTRADOR && nuevoRol != Rol.ADMINISTRADOR
                    && usuarios.countByRol(Rol.ADMINISTRADOR) <= 1) {
                // Sin administradores nadie podría administrar la tienda.
                e.agregar("role", "Debe existir al menos un administrador.");
            }
        }
        e.lanzarSiHay();
        verificarCorreoLibre(req.email(), usuario.getRun());
        copiarDatos(usuario, req);
        if (nuevoRol != null) {
            usuario.setRol(nuevoRol);
        }
        if (req.password() != null && !req.password().isEmpty()) {
            usuario.setPassword(encoder.encode(req.password()));
        }
        return Mapeador.aDto(usuarios.save(usuario));
    }

    private void verificarCorreoLibre(String email, String runPropio) {
        String correo = Texto.limpio(email).toLowerCase();
        if (usuarios.existsByEmailIgnoreCaseAndRunNot(correo, runPropio)) {
            String mensaje = "Este correo ya está registrado.";
            throw ApiException.conflicto(mensaje, Map.of("email", mensaje));
        }
    }

    private Errores validarFormulario(UsuarioRequest req, boolean crear) {
        Errores e = new Errores()
                .agregar("name", Validador.validarRequerido(req.name(), "El nombre", 50))
                .agregar("lastname", Validador.validarRequerido(req.lastname(), "Los apellidos", 100))
                .agregar("email", Validador.validarEmail(req.email()))
                .agregar("region", Validador.validarRegionComuna(req.region(), req.comuna()))
                .agregar("address", Validador.validarRequerido(req.address(), "La dirección", 300));
        if (crear) {
            e.agregar("run", Validador.validarRun(req.run()));
            e.agregar("password", Validador.validarPassword(req.password()));
            e.agregar("passwordConfirm", Validador.validarConfirmacion(req.password(), req.passwordConfirm()));
        } else if (req.password() != null && !req.password().isEmpty()) {
            // En edición la contraseña es opcional: solo se valida si se quiere cambiar.
            e.agregar("password", Validador.validarPassword(req.password()));
            e.agregar("passwordConfirm", Validador.validarConfirmacion(req.password(), req.passwordConfirm()));
        }
        return e;
    }

    private void copiarDatos(Usuario usuario, UsuarioRequest req) {
        usuario.setNombre(req.name().trim());
        usuario.setApellidos(req.lastname().trim());
        usuario.setEmail(req.email().trim().toLowerCase());
        usuario.setRegion(req.region());
        usuario.setComuna(req.comuna());
        usuario.setDireccion(req.address().trim());
    }

    private Usuario buscar(String run) {
        return usuarios.findById(run)
                .orElseThrow(() -> ApiException.noEncontrado("El usuario con RUN \"" + run + "\" no existe."));
    }

    private Usuario buscarPorEmail(String email) {
        return usuarios.findByEmailIgnoreCase(String.valueOf(email))
                .orElseThrow(() -> ApiException.noEncontrado("El usuario no existe."));
    }
}
