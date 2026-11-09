package com.guaria.service;

import com.guaria.domain.Rol;
import com.guaria.domain.Usuario;
import com.guaria.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga el usuario que intenta ingresar. Spring Security usa este servicio
 * junto con el PasswordEncoder (BCrypt) para validar la contraseña.
 *
 * - Si la cuenta no se ha verificado por correo queda deshabilitada.
 * - Si tiene un bloqueo vigente por intentos fallidos queda bloqueada (HU-07).
 *
 * @author Emilio José Miranda Elizondo
 */
@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByCorreo(UsuarioService.normalizarCorreo(correo))
                .orElseThrow(() -> new UsernameNotFoundException("No existe el usuario " + correo));
        String[] roles = usuario.getRoles().stream().map(Rol::getRol).toArray(String[]::new);
        return User.withUsername(usuario.getCorreo())
                .password(usuario.getPassword())
                .roles(roles)
                .accountLocked(usuario.isBloqueado())
                .disabled(!usuario.isActivo())
                .build();
    }
}
