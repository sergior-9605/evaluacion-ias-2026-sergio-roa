package com.ias.evaluacion.domain.model.deductible;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.DocumentType;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.support.InMemoryRepositories;
import com.ias.evaluacion.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Estrategias de deducible")
class DeductibleStrategiesTest {

    private static DeductibleCondition condition(Coverage coverage) {
        return TestData.conditions().stream().filter(c -> c.coverage() == coverage).findFirst().orElseThrow();
    }

    @Nested
    @DisplayName("Porcentaje de la pérdida con mínimo")
    class LossPercentage {

        private final LossPercentageDeductibleStrategy strategy = new LossPercentageDeductibleStrategy();

        @ParameterizedTest(name = "{0} pérdida {1} → deducible {2}, neto {3}")
        @CsvSource({
                "DANOS_AGUA, 3200000,  1000000, 2200000",
                "INCENDIO,   25000000, 2500000, 22500000",
                "HURTO,      10000000, 1500000, 8500000",
                "HURTO,      5000000,  1000000, 4000000",
                "INCENDIO,   10000005, 1000001, 9000004",
                "INCENDIO,   600000,   600000,  0"
        })
        void debeAplicarPorcentajeConMinimoSinSuperarLaPerdida(Coverage coverage, long loss, long deductible, long net) {
            DeductibleQuote quote = strategy.quote(new DeductibleRequest(TestData.HOG_2025_01877, condition(coverage),
                    OffsetDateTime.parse("2026-11-17T14:00-05:00"), loss));

            assertThat(quote.deductible()).isEqualTo(deductible);
            assertThat(quote.netValue()).isEqualTo(net);
            assertThat(quote.seismicEventStart()).isNull();
        }
    }

    @Nested
    @DisplayName("Terremoto: una vez por evento sísmico de 72 h")
    class SeismicEvent {

        private final Policy policy = TestData.HOG_2026_00315; // 2 % de 380.000.000 = 7.600.000

        @Test
        @DisplayName("A las 72 h exactas del primer movimiento empieza un evento nuevo")
        void debeIniciarEventoNuevoALas72HorasExactas() {
            InMemoryRepositories.Claims claims = claimsWithEvent("2026-11-14T03:12-05:00", 7_600_000L);
            SeismicEventDeductibleStrategy strategy = new SeismicEventDeductibleStrategy(claims);

            DeductibleQuote justBefore = strategy.quote(request("2026-11-17T03:11-05:00", 5_000_000L));
            DeductibleQuote atBoundary = strategy.quote(request("2026-11-17T03:12-05:00", 5_000_000L));

            assertThat(justBefore.deductible()).isZero();
            assertThat(justBefore.netValue()).isEqualTo(5_000_000L);
            assertThat(atBoundary.deductible()).isEqualTo(5_000_000L);
            assertThat(atBoundary.seismicEventStart()).isEqualTo(OffsetDateTime.parse("2026-11-17T03:12-05:00"));
        }

        @Test
        @DisplayName("Un movimiento anterior reportado tarde, a menos de 72 h del evento registrado, se une a ese evento")
        void debeUnirAlEventoUnMovimientoAnteriorReportadoTarde() {
            InMemoryRepositories.Claims claims = claimsWithEvent("2026-11-16T10:00-05:00", 7_000_000L);

            DeductibleQuote quote = new SeismicEventDeductibleStrategy(claims)
                    .quote(request("2026-11-15T10:00-05:00", 3_000_000L));

            assertThat(quote.deductible()).isEqualTo(600_000L);
            assertThat(quote.seismicEventStart()).isEqualTo(OffsetDateTime.parse("2026-11-16T10:00-05:00"));
        }

        @Test
        @DisplayName("El primer reclamo de un evento cobra hasta el deducible del evento y nunca más que la pérdida")
        void debeCobrarHastaElDeducibleDelEvento() {
            SeismicEventDeductibleStrategy strategy = new SeismicEventDeductibleStrategy(new InMemoryRepositories.Claims());

            DeductibleQuote quote = strategy.quote(request("2026-11-14T03:12-05:00", 10_000_000L));

            assertThat(quote.deductible()).isEqualTo(7_600_000L);
            assertThat(quote.netValue()).isEqualTo(2_400_000L);
        }

        private DeductibleRequest request(String occurredAt, long loss) {
            return new DeductibleRequest(policy, condition(Coverage.TERREMOTO), OffsetDateTime.parse(occurredAt), loss);
        }

        private InMemoryRepositories.Claims claimsWithEvent(String start, long applied) {
            InMemoryRepositories.Claims claims = new InMemoryRepositories.Claims();
            OffsetDateTime eventStart = OffsetDateTime.parse(start);
            claims.save(Claim.register("R-2026-000900", policy.id(), Coverage.TERREMOTO, eventStart, applied, "Sismo",
                    new Reporter(DocumentType.CC, "123456", "Ana", "3001234567"),
                    new DeductibleQuote(applied, 0, eventStart, 1), "asesor", eventStart));
            return claims;
        }
    }

    @Test
    @DisplayName("La calculadora elige la estrategia por el método configurado en la tabla")
    void debeElegirLaEstrategiaSegunElMetodoConfigurado() {
        InMemoryRepositories.Claims claims = new InMemoryRepositories.Claims();
        DeductibleCalculator calculator = new DeductibleCalculator(new InMemoryRepositories.Conditions(TestData.conditions()),
                List.of(new LossPercentageDeductibleStrategy(), new SeismicEventDeductibleStrategy(claims)));

        DeductibleQuote quote = calculator.quote(TestData.COP_2024_00011, Coverage.TERREMOTO,
                OffsetDateTime.parse("2026-11-14T03:12-05:00"), 2_000_000_000L);

        assertThat(quote.deductible()).isEqualTo(1_360_000_000L);
        assertThat(quote.netValue()).isEqualTo(640_000_000L);
    }
}
