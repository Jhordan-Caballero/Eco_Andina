package com.gestion.residuos.Eco_Andino.monitoreo;

import com.gestion.residuos.Eco_Andino.util.TextoUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Contexto de los logs (MDC): agrega el usuario autenticado a cada línea que se escriba mientras se atiende
 * la petición, para saber quién hizo qué sin tener que cruzar el log con la auditoría.
 * Se registra dentro de la cadena de Spring Security, justo después de validar el JWT (ver SecurityConfig),
 * porque antes de ese punto todavía no se conoce al usuario. El identificador de transacción y la IP los
 * agrega {@link RegistroPeticionesFilter}, que se ejecuta antes.
 */
public class ContextoLogFilter extends OncePerRequestFilter {
    public static final String MDC_USUARIO = "usuario";
    /** Atributo de la petición con el usuario, para que RegistroPeticionesFilter lo escriba al terminar. */
    public static final String ATRIBUTO_USUARIO = "ecoandina.usuario";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        boolean conUsuario = autenticacion != null && autenticacion.isAuthenticated()
                && !(autenticacion instanceof AnonymousAuthenticationToken);
        if (conUsuario) {
            String usuario = TextoUtil.paraLog(autenticacion.getName());
            MDC.put(MDC_USUARIO, usuario);
            request.setAttribute(ATRIBUTO_USUARIO, usuario);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_USUARIO);
        }
    }
}
