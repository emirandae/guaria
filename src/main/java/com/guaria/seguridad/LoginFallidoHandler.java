package com.guaria.seguridad;

import com.guaria.dto.Url;
import com.guaria.service.UsuarioService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * Qué pasa cuando el ingreso falla (HU-07):
 * - Cuenta bloqueada: se avisa que debe esperar 15 minutos.
 * - Cuenta sin verificar: se avisa que revise su correo.
 * - Contraseña incorrecta: se suma un intento; al quinto la cuenta se bloquea.
 *
 * @author Emilio José Miranda Elizondo
 */
@Component
public class LoginFallidoHandler implements AuthenticationFailureHandler {

    private final UsuarioService usuarioService;
    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    public LoginFallidoHandler(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {
        String correo = request.getParameter("correo");
        String codigo;
        if (exception instanceof LockedException) {
            codigo = "bloqueado";
        } else if (exception instanceof DisabledException) {
            codigo = "inactivo";
        } else if (usuarioService.registrarIngresoFallido(correo)) {
            codigo = "bloqueado";
        } else {
            codigo = "credenciales";
        }

        String destino = request.getParameter("destino");
        String url = Url.de("/login")
                .param("error", codigo)
                .param("correo", (correo != null && !correo.isBlank() && correo.length() <= 75) ? correo.trim() : null)
                .param("destino", Destino.esSeguro(destino) ? destino : null)
                .toString();
        redirectStrategy.sendRedirect(request, response, url);
    }
}
