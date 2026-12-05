package com.gestion.residuos.Eco_Andino.monitoreo;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Contexto de los logs (MDC): id de transacción, IP y usuario por petición, y limpieza al terminar. */
class RegistroPeticionesFilterTest {

    private final RegistroPeticionesFilter registro = new RegistroPeticionesFilter(1000);
    private final ContextoLogFilter contexto = new ContextoLogFilter();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    void agregaIdDeTransaccionEIpMientrasSeAtiendeLaPeticion() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/dashboard");
        request.setRemoteAddr("10.0.0.7");
        MockHttpServletResponse response = new MockHttpServletResponse();
        Map<String, String> visto = new HashMap<>();

        registro.doFilter(request, response, (req, res) -> visto.putAll(MDC.getCopyOfContextMap()));

        String txId = response.getHeader(RegistroPeticionesFilter.CABECERA_ID);
        assertThat(txId).hasSize(8);
        assertThat(visto).containsEntry("txId", txId).containsEntry("ip", "10.0.0.7");
        // Al terminar no debe quedar nada en el hilo (los hilos de Tomcat se reutilizan)
        assertThat(MDC.get("txId")).isNull();
        assertThat(MDC.get("ip")).isNull();
    }

    @Test
    void agregaElUsuarioAutenticadoYLoQuitaAlTerminar() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "supervisor", null, AuthorityUtils.createAuthorityList("ROLE_SUPERVISOR_AMBIENTAL")));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/generaciones");
        Map<String, String> visto = new HashMap<>();

        contexto.doFilter(request, new MockHttpServletResponse(), (req, res) -> visto.putAll(MDC.getCopyOfContextMap()));

        assertThat(visto).containsEntry("usuario", "supervisor");
        assertThat(request.getAttribute(ContextoLogFilter.ATRIBUTO_USUARIO)).isEqualTo("supervisor");
        assertThat(MDC.get("usuario")).isNull();
    }

    @Test
    void sinSesionNoAgregaUsuario() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        Map<String, String> visto = new HashMap<>();

        contexto.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
            Map<String, String> copia = MDC.getCopyOfContextMap();
            if (copia != null) {
                visto.putAll(copia);
            }
        });

        assertThat(visto).doesNotContainKey("usuario");
        assertThat(request.getAttribute(ContextoLogFilter.ATRIBUTO_USUARIO)).isNull();
    }

    @Test
    void ignoraLasRutasQueNoSonDeLaApi() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();

        registro.doFilter(request, response, (req, res) -> { });

        assertThat(response.getHeader(RegistroPeticionesFilter.CABECERA_ID)).isNull();
    }
}
