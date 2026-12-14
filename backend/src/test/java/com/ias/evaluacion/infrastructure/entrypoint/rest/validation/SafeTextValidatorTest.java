package com.ias.evaluacion.infrastructure.entrypoint.rest.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("@SafeText: rechazo de XSS")
class SafeTextValidatorTest {

    private final SafeTextValidator validator = new SafeTextValidator();

    @ParameterizedTest(name = "acepta: {0}")
    @ValueSource(strings = {
            "Filtración en el baño del segundo piso; techo y pared afectados.",
            "Grietas en la fachada después del sismo (torre 3, apto 502).",
            "Señora Muñoz reporta daño: ¿cubre la póliza? ¡Urgente!",
            "Monto aproximado: $2.400.000 — 50 % del mueble",
            "La conexión eléctrica falló"
    })
    void debeAceptarTextoLegitimoConTildesYSignos(String text) {
        assertThat(validator.isValid(text, null)).isTrue();
    }

    @ParameterizedTest(name = "rechaza: {0}")
    @ValueSource(strings = {
            "<script>alert(1)</script>",
            "texto <img src=x>",
            "JaVaScRiPt:alert(1)",
            "vbscript:msgbox",
            "data:text/html;base64,PHNjcmlwdD4=",
            "x\" onerror=alert(1)",
            "ONLOAD = hack()",
            "&#60;script&#62;",
            "%3Cscript%3E",
            "＜script＞"
    })
    void debeRechazarVectoresXss(String text) {
        assertThat(validator.isValid(text, null)).isFalse();
    }

    @Test
    @DisplayName("null es válido (la obligatoriedad la valida @NotBlank)")
    void debeAceptarNulo() {
        assertThat(validator.isValid(null, null)).isTrue();
    }
}
