package com.guaria.seguridad;

import com.guaria.service.UsuarioService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

/**
 * Qué pasa cuando el ingreso es correcto (HU-07):
 * 1. Se reinicia el contador de intentos fallidos.
 * 2. Se regresa a la página desde la que se pidió ingresar (parámetro
 *    "destino" o la página protegida que se intentó abrir).
 * 3. Si no hay a dónde regresar, el personal va al panel y los clientes al
 *    inicio. El carrito está guardado en la base, así que se conserva.
 *
 * @author Emilio José Miranda Elizondo
 */
@Component
public class LoginExitosoHandler implements AuthenticationSuccessHandler {

    private final UsuarioService usuarioService;
    private final RequestCache requestCache = new HttpSessionRequestCache();
    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    public LoginExitosoHandler(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {
        usuarioService.registrarIngresoExitoso(authentication.getName());

        String destino = request.getParameter("destino");
        SavedRequest guardada = requestCache.getRequest(request, response);
        String url;
        if (Destino.esSeguro(destino)) {
            url = destino;
        } else if (guardada != null) {
            url = guardada.getRedirectUrl();
        } else if (esPersonal(authentication)) {
            url = "/admin/producto/listado";
        } else {
            url = "/";
        }
        requestCache.removeRequest(request, response);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
        }
        redirectStrategy.sendRedirect(request, response, url);
    }

    private boolean esPersonal(Authentication authentication) {
        for (GrantedAuthority autoridad : authentication.getAuthorities()) {
            String nombre = autoridad.getAuthority();
            if ("ROLE_ADMIN".equals(nombre) || "ROLE_VENDEDOR".equals(nombre)) {
                return true;
            }
        }
        return false;
    }
}
