package com.guaria.service;

import com.guaria.domain.Rol;
import com.guaria.domain.Token;
import com.guaria.domain.Usuario;
import com.guaria.dto.RegistroForm;
import com.guaria.repository.RolRepository;
import com.guaria.repository.TokenRepository;
import com.guaria.repository.UsuarioRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuentas de usuario: registro con verificación por correo (HU-06), ingreso
 * con bloqueo por intentos fallidos y recuperación de la contraseña (HU-07),
 * y administración de roles desde el panel.
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final TokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConstanteService constanteService;

    public UsuarioService(UsuarioRepository usuarioRepository, RolRepository rolRepository,
            TokenRepository tokenRepository, PasswordEncoder passwordEncoder, ConstanteService constanteService) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.constanteService = constanteService;
    }

    public static String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> getPorCorreo(String correo) {
        return usuarioRepository.findByCorreo(normalizarCorreo(correo));
    }

    /* Usuario con sesión iniciada, si hay */
    @Transactional(readOnly = true)
    public Optional<Usuario> getUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return getPorCorreo(auth.getName());
    }

    @Transactional(readOnly = true)
    public boolean existeCorreo(String correo) {
        return usuarioRepository.existsByCorreo(normalizarCorreo(correo));
    }

    // ------------------------------------------------------------ registro (HU-06)
    /*
     * Crea la cuenta inactiva con el rol USER y devuelve el código del enlace
     * de activación que se envía por correo.
     */
    @Transactional
    public String registrar(RegistroForm form) {
        String correo = normalizarCorreo(form.getCorreo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new IllegalStateException("registro.error.correo.existe");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(form.getNombre().trim());
        usuario.setCorreo(correo);
        usuario.setTelefono(form.getTelefono().trim());
        usuario.setPassword(passwordEncoder.encode(form.getPassword()));
        usuario.setActivo(false);
        Set<Rol> roles = new HashSet<>();
        rolRepository.findByRol(Rol.USER).ifPresent(roles::add);
        usuario.setRoles(roles);
        usuario = usuarioRepository.save(usuario);

        int horas = constanteService.getEntero(ConstanteService.HORAS_ACTIVACION, 24);
        return crearToken(usuario, Token.Tipo.ACTIVACION, LocalDateTime.now().plusHours(horas));
    }

    /* Activa la cuenta con el enlace del correo. Devuelve el correo activado */
    @Transactional
    public Optional<String> activar(String valor) {
        Optional<Token> token = tokenRepository.findByValorAndTipo(valor, Token.Tipo.ACTIVACION).filter(Token::isVigente);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        Usuario usuario = token.get().getUsuario();
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
        token.get().setUsado(true);
        tokenRepository.save(token.get());
        return Optional.of(usuario.getCorreo());
    }

    /* Nuevo enlace de activación para una cuenta que aún no se verificó */
    @Transactional
    public Optional<String> reenviarActivacion(String correo) {
        Optional<Usuario> usuario = getPorCorreo(correo).filter(u -> !u.isActivo());
        if (usuario.isEmpty()) {
            return Optional.empty();
        }
        int horas = constanteService.getEntero(ConstanteService.HORAS_ACTIVACION, 24);
        return Optional.of(crearToken(usuario.get(), Token.Tipo.ACTIVACION, LocalDateTime.now().plusHours(horas)));
    }

    // ------------------------------------------------------------ recuperación (HU-07)
    /* Crea el enlace para cambiar la contraseña; vence en 30 minutos */
    @Transactional
    public Optional<String> crearTokenRecuperacion(String correo) {
        Optional<Usuario> usuario = getPorCorreo(correo);
        if (usuario.isEmpty()) {
            return Optional.empty();
        }
        int minutos = constanteService.getEntero(ConstanteService.MINUTOS_RECUPERACION, 30);
        return Optional.of(crearToken(usuario.get(), Token.Tipo.RECUPERACION, LocalDateTime.now().plusMinutes(minutos)));
    }

    @Transactional(readOnly = true)
    public boolean esTokenRecuperacionValido(String valor) {
        return tokenRepository.findByValorAndTipo(valor, Token.Tipo.RECUPERACION).filter(Token::isVigente).isPresent();
    }

    /*
     * Cambia la contraseña con el enlace. También desbloquea la cuenta y la
     * activa, porque la persona demostró que controla el correo.
     */
    @Transactional
    public boolean restablecer(String valor, String password) {
        Optional<Token> token = tokenRepository.findByValorAndTipo(valor, Token.Tipo.RECUPERACION).filter(Token::isVigente);
        if (token.isEmpty()) {
            return false;
        }
        Usuario usuario = token.get().getUsuario();
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
        token.get().setUsado(true);
        tokenRepository.save(token.get());
        return true;
    }

    private String crearToken(Usuario usuario, Token.Tipo tipo, LocalDateTime expira) {
        Token token = new Token();
        token.setUsuario(usuario);
        token.setTipo(tipo);
        token.setValor(UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", ""));
        token.setExpira(expira);
        token.setUsado(false);
        tokenRepository.save(token);
        return token.getValor();
    }

    // ------------------------------------------------------------ ingreso (HU-07)
    @Transactional
    public void registrarIngresoExitoso(String correo) {
        getPorCorreo(correo).ifPresent(u -> {
            u.setIntentosFallidos(0);
            u.setBloqueadoHasta(null);
            usuarioRepository.save(u);
        });
    }

    /*
     * Suma un intento fallido. Al llegar al máximo (5) la cuenta se bloquea
     * por 15 minutos. Devuelve true si la cuenta quedó bloqueada.
     */
    @Transactional
    public boolean registrarIngresoFallido(String correo) {
        Optional<Usuario> encontrado = getPorCorreo(correo);
        if (encontrado.isEmpty()) {
            return false;
        }
        Usuario usuario = encontrado.get();
        int maximo = constanteService.getEntero(ConstanteService.INTENTOS, 5);
        int minutos = constanteService.getEntero(ConstanteService.MINUTOS_BLOQUEO, 15);
        usuario.setIntentosFallidos(usuario.getIntentosFallidos() + 1);
        boolean bloquear = usuario.getIntentosFallidos() >= maximo;
        if (bloquear) {
            usuario.setBloqueadoHasta(LocalDateTime.now().plusMinutes(minutos));
            usuario.setIntentosFallidos(0);
        }
        usuarioRepository.save(usuario);
        return bloquear;
    }

    // ------------------------------------------------------------ panel de usuarios
    @Transactional(readOnly = true)
    public List<Usuario> getUsuarios() {
        return usuarioRepository.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Rol> getRoles() {
        return rolRepository.findAllByOrderByIdRolAsc();
    }

    /* Cambia los roles de un usuario. Nadie se puede quitar a sí mismo el rol ADMIN */
    @Transactional
    public void actualizarRoles(Integer idUsuario, List<String> roles, String correoActual) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("usuario.error.noExiste"));
        List<String> elegidos = roles == null ? List.of() : roles;
        if (usuario.getCorreo().equals(normalizarCorreo(correoActual)) && !elegidos.contains(Rol.ADMIN)) {
            throw new IllegalStateException("usuario.error.propioAdmin");
        }
        Set<Rol> nuevos = new HashSet<>();
        for (String nombre : elegidos) {
            rolRepository.findByRol(nombre).ifPresent(nuevos::add);
        }
        usuario.getRoles().clear();
        usuario.getRoles().addAll(nuevos);
        usuarioRepository.save(usuario);
    }

    /* Activa o desactiva una cuenta. Nadie se puede desactivar a sí mismo */
    @Transactional
    public Usuario alternarActivo(Integer idUsuario, String correoActual) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("usuario.error.noExiste"));
        if (usuario.getCorreo().equals(normalizarCorreo(correoActual))) {
            throw new IllegalStateException("usuario.error.propioEstado");
        }
        usuario.setActivo(!usuario.isActivo());
        return usuarioRepository.save(usuario);
    }

    @Transactional
    public void desbloquear(Integer idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("usuario.error.noExiste"));
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);
    }
}
