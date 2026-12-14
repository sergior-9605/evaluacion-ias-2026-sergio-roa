package com.ias.evaluacion.infrastructure.entrypoint.rest;

import com.ias.evaluacion.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@DisplayName("Protección transversal: cabeceras, XSS y errores en ProblemDetail")
class SecurityAndErrorHandlingTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("Las respuestas llevan CSP, nosniff, X-Frame-Options y Referrer-Policy")
    void debeIncluirCabecerasDeSeguridad() throws Exception {
        mvc.perform(get("/test/eco").param("q", "hola"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    @Test
    @DisplayName("XSS en el cuerpo → 400 sin reflejar la entrada")
    void debeRechazarXssEnElCuerpo() throws Exception {
        mvc.perform(post("/test/eco").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"<script>alert('x')</script>\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("texto"))
                .andExpect(content().string(not(containsString("alert"))));
    }

    @Test
    @DisplayName("XSS en un parámetro de consulta → 400 sin reflejar la entrada")
    void debeRechazarXssEnParametroDeConsulta() throws Exception {
        mvc.perform(get("/test/eco").param("q", "javascript:alert(1)"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("q"))
                .andExpect(content().string(not(containsString("alert"))));
    }

    @Test
    @DisplayName("JSON malformado → 400")
    void debeResponder400ConJsonMalformado() throws Exception {
        mvc.perform(post("/test/eco").contentType(MediaType.APPLICATION_JSON).content("{\"texto\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @DisplayName("Ruta inexistente → 404 en ProblemDetail")
    void debeResponder404EnRutaInexistente() throws Exception {
        mvc.perform(get("/no-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }
}
