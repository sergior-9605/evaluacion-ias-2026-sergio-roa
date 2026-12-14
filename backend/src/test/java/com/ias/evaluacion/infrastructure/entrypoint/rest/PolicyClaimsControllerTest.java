package com.ias.evaluacion.infrastructure.entrypoint.rest;

import com.ias.evaluacion.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Cada prueba corre en una transacción que se revierte: no deja reclamaciones para las demás. */
@IntegrationTest
@Transactional
@DisplayName("API /polizas/{numeroPoliza}/reclamaciones")
class PolicyClaimsControllerTest {

    private static final String URL = "/polizas/{numeroPoliza}/reclamaciones";

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("201: registra las reclamaciones de la semana con los deducibles esperados; 422 la no contratada")
    void debeRegistrarLasReclamacionesDeLaSemana() throws Exception {
        register("HOG-2026-00315", body("TERREMOTO", "2026-11-14T03:12:00-05:00", 6_800_000L, "1098765432"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroReclamacion", matchesPattern("^R-2026-\\d{6}$")))
                .andExpect(jsonPath("$.estado").value("REGISTRADA"))
                .andExpect(jsonPath("$.deducibleAplicado").value(6_800_000))
                .andExpect(jsonPath("$.valorNetoEstimado").value(0));

        register("HOG-2026-00315", body("TERREMOTO", "2026-11-16T21:40:00-05:00", 4_500_000L, "1098765432"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deducibleAplicado").value(800_000))
                .andExpect(jsonPath("$.valorNetoEstimado").value(3_700_000))
                .andExpect(jsonPath("$.eventoSismicoInicio").value("2026-11-14T03:12:00-05:00"));

        register("HOG-2026-00902", body("TERREMOTO", "2026-11-14T03:12:00-05:00", 12_000_000L, "1098765432"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("La póliza no tiene contratado el amparo TERREMOTO."));

        register("HOG-2025-01877", body("DANOS_AGUA", "2026-11-17T14:00:00-05:00", 3_200_000L, "1098765432"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deducibleAplicado").value(1_000_000))
                .andExpect(jsonPath("$.valorNetoEstimado").value(2_200_000));

        register("HOG-2026-00315", body("TERREMOTO", "2026-11-17T08:05:00-05:00", 2_000_000L, "1098765432"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deducibleAplicado").value(2_000_000))
                .andExpect(jsonPath("$.valorNetoEstimado").value(0))
                .andExpect(jsonPath("$.eventoSismicoInicio").value("2026-11-17T08:05:00-05:00"));
    }

    @Test
    @DisplayName("200: si vuelven a llamar por el mismo daño devuelve la misma reclamación y no crea otra")
    void debeDevolverLaMismaReclamacionCuandoSeReportaElMismoDano() throws Exception {
        String body = body("DANOS_AGUA", "2026-11-17T14:00:00-05:00", 3_200_000L, "1098765432");
        String first = register("HOG-2025-01877", body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String number = first.replaceAll(".*\"numeroReclamacion\":\"([^\"]+)\".*", "$1");

        register("HOG-2025-01877", body.replace("3200000", "5000000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroReclamacion").value(number))
                .andExpect(jsonPath("$.deducibleAplicado").value(1_000_000));

        mvc.perform(get(URL, "HOG-2025-01877"))
                .andExpect(jsonPath("$.reclamaciones.totalElementos").value(2));
    }

    @Test
    @DisplayName("400: lista cada campo inválido con su mensaje, sin reflejar los valores enviados")
    void debeResponder400ConLosCamposInvalidos() throws Exception {
        String body = """
                {"fechaHoraOcurrencia":"2026-11-17T14:00:00-05:00","valorEstimadoPerdida":-5,
                 "descripcion":"Daño","reportante":{"tipoDocumento":"CC","numeroDocumento":"12",
                 "nombre":"Ana","telefono":"2157782140"}}""";

        register("HOG-2025-01877", body)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", hasItem("amparo")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("valorEstimadoPerdida")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("reportante.numeroDocumento")))
                .andExpect(jsonPath("$.errors[*].message", hasItem("La cédula de ciudadanía debe tener entre 6 y 10 dígitos.")))
                .andExpect(jsonPath("$.errors[*].message",
                        hasItem("El teléfono debe ser un celular colombiano de 10 dígitos que empiece por 3.")))
                .andExpect(content().string(not(containsString("2157782140"))));
    }

    @Test
    @DisplayName("400: la ocurrencia no puede ser posterior al momento del registro")
    void debeResponder400CuandoLaOcurrenciaEsFutura() throws Exception {
        register("HOG-2025-01877", body("INCENDIO", "2026-11-19T10:05:00-05:00", 3_000_000L, "1098765432"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("fechaHoraOcurrencia"));
    }

    @Test
    @DisplayName("400: un amparo inexistente se informa en su campo sin reflejar el valor")
    void debeResponder400ConAmparoDesconocido() throws Exception {
        register("HOG-2025-01877", body("INUNDACION", "2026-11-17T14:00:00-05:00", 3_000_000L, "1098765432"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("amparo"))
                .andExpect(content().string(not(containsString("INUNDACION"))));
    }

    @Test
    @DisplayName("400: falta la cabecera del asesor")
    void debeResponder400SinCabeceraDeAsesor() throws Exception {
        mvc.perform(post(URL, "HOG-2025-01877").contentType(MediaType.APPLICATION_JSON)
                        .content(body("INCENDIO", "2026-11-17T14:00:00-05:00", 3_000_000L, "1098765432")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("X-Asesor-Id"));
    }

    @Test
    @DisplayName("400: XSS en la descripción se rechaza sin reflejar la entrada")
    void debeRechazarXssEnLaDescripcion() throws Exception {
        String body = body("INCENDIO", "2026-11-17T14:00:00-05:00", 3_000_000L, "1098765432")
                .replace("Daño reportado en la llamada.", "<script>alert(1)</script>");

        register("HOG-2025-01877", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("descripcion"))
                .andExpect(jsonPath("$.errors[0].message").value("El texto contiene caracteres o patrones no permitidos."))
                .andExpect(content().string(not(containsString("script"))));
    }

    @Test
    @DisplayName("400: XSS en el número de póliza se rechaza sin reflejar la entrada")
    void debeRechazarXssEnElNumeroDePoliza() throws Exception {
        mvc.perform(get(URL, "<img src=x onerror=alert(1)>"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[*].field", hasItem("numeroPoliza")))
                .andExpect(content().string(not(containsString("onerror"))))
                .andExpect(content().string(not(containsString("img"))));
    }

    @Test
    @DisplayName("404: la póliza no existe")
    void debeResponder404CuandoLaPolizaNoExiste() throws Exception {
        register("HOG-2026-99999", body("INCENDIO", "2026-11-17T14:00:00-05:00", 3_000_000L, "1098765432"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No existe una póliza con el número indicado."));
        mvc.perform(get(URL, "HOG-2026-99999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("422: la ocurrencia está fuera de la vigencia")
    void debeResponder422CuandoLaOcurrenciaEstaFueraDeVigencia() throws Exception {
        register("HOG-2026-00902", body("INCENDIO", "2026-05-09T23:59:00-05:00", 3_000_000L, "1098765432"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("fuera del período de cobertura")));
    }

    @Test
    @DisplayName("simular=true: devuelve deducible, neto y versión sin reportante y sin guardar")
    void debeSimularSinGuardar() throws Exception {
        mvc.perform(post(URL, "HOG-2026-00315").param("simular", "true").header("X-Asesor-Id", "asesor-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amparo":"TERREMOTO","fechaHoraOcurrencia":"2026-11-14T03:12:00-05:00",
                                 "valorEstimadoPerdida":6800000}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deducibleAplicado").value(6_800_000))
                .andExpect(jsonPath("$.valorNetoEstimado").value(0))
                .andExpect(jsonPath("$.versionCondiciones").value(1));

        mvc.perform(get(URL, "HOG-2026-00315"))
                .andExpect(jsonPath("$.reclamaciones.totalElementos").value(0));
    }

    @Test
    @DisplayName("409: la versión de condiciones de la vista previa ya no es la vigente")
    void debeResponder409CuandoLaVersionDeCondicionesCambio() throws Exception {
        String body = body("INCENDIO", "2026-11-17T14:00:00-05:00", 3_000_000L, "1098765432")
                .replace("\"reportante\"", "\"versionCondiciones\":2,\"reportante\"");

        register("HOG-2025-01877", body).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("GET: resumen de la póliza y reclamaciones paginadas, más reciente primero, con datos enmascarados")
    void debeListarResumenYReclamacionesPaginadasYEnmascaradas() throws Exception {
        register("HOG-2025-01877", body("DANOS_AGUA", "2026-11-17T14:00:00-05:00", 3_200_000L, "1098765432"))
                .andExpect(status().isCreated());

        mvc.perform(get(URL, "HOG-2025-01877").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("no-store")))
                .andExpect(jsonPath("$.poliza.numero").value("HOG-2025-01877"))
                .andExpect(jsonPath("$.poliza.tipo").value("INDIVIDUAL"))
                .andExpect(jsonPath("$.poliza.inmueble").value("Casa"))
                .andExpect(jsonPath("$.poliza.ciudad").value("Piedecuesta"))
                .andExpect(jsonPath("$.poliza.valorAseguradoInmueble").value(520_000_000))
                .andExpect(jsonPath("$.poliza.amparos.length()").value(4))
                .andExpect(jsonPath("$.poliza.inicioVigencia").value("2025-12-15"))
                .andExpect(jsonPath("$.poliza.finVigencia").value("2026-12-14"))
                .andExpect(jsonPath("$.reclamaciones.totalElementos").value(2))
                .andExpect(jsonPath("$.reclamaciones.totalPaginas").value(2))
                .andExpect(jsonPath("$.reclamaciones.contenido.length()").value(1))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].fechaHoraOcurrencia").value("2026-11-17T14:00:00-05:00"))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].reportante.numeroDocumento").value("******5432"))
                .andExpect(content().string(not(containsString("1098765432"))));

        mvc.perform(get(URL, "HOG-2025-01877").param("page", "1").param("size", "1"))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].numero").value("R-2026-000871"))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].estado").value("CERRADA"))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].deducibleAplicado").value(1_000_000))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].reportante.numeroDocumento").value("******1287"))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].reportante.telefono").value("******2140"))
                .andExpect(jsonPath("$.reclamaciones.contenido[0].reportante.nombre").value("Marta Lucía Pinzón Ardila"))
                .andExpect(content().string(not(containsString("63541287"))))
                .andExpect(content().string(not(containsString("3157782140"))));
    }

    @Test
    @DisplayName("400: el tamaño de página no puede superar 50")
    void debeResponder400CuandoElTamanoDePaginaSuperaElMaximo() throws Exception {
        mvc.perform(get(URL, "COP-2024-00011").param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("size"))
                .andExpect(jsonPath("$.errors[0].message").value("El tamaño de página debe estar entre 1 y 50."));
    }

    private ResultActions register(String policyNumber, String body) throws Exception {
        return mvc.perform(post(URL, policyNumber).header("X-Asesor-Id", "asesor-001")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String body(String coverage, String occurredAt, long loss, String document) {
        return """
                {"amparo":"%s","fechaHoraOcurrencia":"%s","valorEstimadoPerdida":%d,
                 "descripcion":"Daño reportado en la llamada.",
                 "reportante":{"tipoDocumento":"CC","numeroDocumento":"%s","nombre":"Ana Gómez","telefono":"3001234567"}}"""
                .formatted(coverage, occurredAt, loss, document);
    }
}
