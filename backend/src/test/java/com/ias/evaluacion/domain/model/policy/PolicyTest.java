package com.ias.evaluacion.domain.model.policy;

import com.ias.evaluacion.domain.exception.BusinessRuleViolationException;
import com.ias.evaluacion.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Cobertura de la póliza")
class PolicyTest {

    private final Policy policy = TestData.HOG_2026_00902; // vigencia 2026-05-10 a 2027-05-09

    @ParameterizedTest(name = "cubre {0}")
    @ValueSource(strings = {"2026-05-10T00:00-05:00", "2027-05-09T23:59-05:00", "2027-05-10T04:59Z"})
    void debeCubrirOcurrenciasDesdeLas0000DelInicioHastaLas2359DelFin(String occurredAt) {
        assertThatCode(() -> policy.ensureCovers(Coverage.INCENDIO, OffsetDateTime.parse(occurredAt)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "no cubre {0}")
    @ValueSource(strings = {"2026-05-09T23:59-05:00", "2027-05-10T00:00-05:00", "2026-05-10T04:59Z"})
    void debeRechazarOcurrenciasFueraDelPeriodoDeCobertura(String occurredAt) {
        assertThatThrownBy(() -> policy.ensureCovers(Coverage.INCENDIO, OffsetDateTime.parse(occurredAt)))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("fuera del período de cobertura");
    }

    @Test
    @DisplayName("Rechaza un amparo no contratado")
    void debeRechazarAmparoNoContratado() {
        assertThatThrownBy(() -> policy.ensureCovers(Coverage.TERREMOTO, OffsetDateTime.parse("2026-11-14T03:12-05:00")))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessage("La póliza no tiene contratado el amparo TERREMOTO.");
    }
}
