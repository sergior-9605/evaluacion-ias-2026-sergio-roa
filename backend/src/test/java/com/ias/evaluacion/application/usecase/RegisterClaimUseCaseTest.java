package com.ias.evaluacion.application.usecase;

import com.ias.evaluacion.domain.exception.BusinessRuleViolationException;
import com.ias.evaluacion.domain.exception.ConflictException;
import com.ias.evaluacion.domain.exception.InvalidFieldException;
import com.ias.evaluacion.domain.exception.ResourceNotFoundException;
import com.ias.evaluacion.domain.model.claim.ClaimStatus;
import com.ias.evaluacion.domain.model.claim.DocumentType;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.deductible.DeductibleCalculator;
import com.ias.evaluacion.domain.model.deductible.DeductibleCondition;
import com.ias.evaluacion.domain.model.deductible.DeductibleMethod;
import com.ias.evaluacion.domain.model.deductible.LossPercentageDeductibleStrategy;
import com.ias.evaluacion.domain.model.deductible.SeismicEventDeductibleStrategy;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.support.InMemoryRepositories;
import com.ias.evaluacion.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static com.ias.evaluacion.domain.model.policy.Coverage.DANOS_AGUA;
import static com.ias.evaluacion.domain.model.policy.Coverage.INCENDIO;
import static com.ias.evaluacion.domain.model.policy.Coverage.TERREMOTO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Registro de reclamaciones: cobertura, deducible y duplicados")
class RegisterClaimUseCaseTest {

    private static final Reporter REPORTER = new Reporter(DocumentType.CC, "1098765432", "Ana Gómez", "3001234567");

    private InMemoryRepositories.Claims claims;
    private InMemoryRepositories.Conditions conditions;
    private RegisterClaimUseCase useCase;

    @BeforeEach
    void setUp() {
        claims = new InMemoryRepositories.Claims();
        conditions = new InMemoryRepositories.Conditions(TestData.conditions());
        DeductibleCalculator calculator = new DeductibleCalculator(conditions,
                List.of(new LossPercentageDeductibleStrategy(), new SeismicEventDeductibleStrategy(claims)));
        useCase = new RegisterClaimUseCase(new InMemoryRepositories.Policies(TestData.policies()), claims, calculator,
                new InMemoryRepositories.DirectUnitOfWork(), TestData.REFERENCE_CLOCK);
    }

    @Test
    @DisplayName("Las 5 reclamaciones de la semana (§4.1) dan los deducibles y netos esperados, en orden de registro")
    void debeCalcularLasReclamacionesDeLaSemanaSegunElEnunciado() {
        ClaimRegistration first = register("HOG-2026-00315", TERREMOTO, "2026-11-14T03:12-05:00", 6_800_000L);
        assertThat(first.claim().deductible()).isEqualTo(6_800_000L);
        assertThat(first.claim().netValue()).isZero();

        ClaimRegistration second = register("HOG-2026-00315", TERREMOTO, "2026-11-16T21:40-05:00", 4_500_000L);
        assertThat(second.claim().deductible()).isEqualTo(800_000L);
        assertThat(second.claim().netValue()).isEqualTo(3_700_000L);
        assertThat(second.claim().seismicEventStart()).isEqualTo(OffsetDateTime.parse("2026-11-14T03:12-05:00"));

        assertThatThrownBy(() -> register("HOG-2026-00902", TERREMOTO, "2026-11-14T03:12-05:00", 12_000_000L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("no tiene contratado el amparo TERREMOTO");

        ClaimRegistration fourth = register("HOG-2025-01877", DANOS_AGUA, "2026-11-17T14:00-05:00", 3_200_000L);
        assertThat(fourth.claim().deductible()).isEqualTo(1_000_000L);
        assertThat(fourth.claim().netValue()).isEqualTo(2_200_000L);

        ClaimRegistration fifth = register("HOG-2026-00315", TERREMOTO, "2026-11-17T08:05-05:00", 2_000_000L);
        assertThat(fifth.claim().deductible()).isEqualTo(2_000_000L);
        assertThat(fifth.claim().netValue()).isZero();
        assertThat(fifth.claim().seismicEventStart()).isEqualTo(OffsetDateTime.parse("2026-11-17T08:05-05:00"));

        assertThat(claims.all()).hasSize(4);
    }

    @Test
    @DisplayName("Asigna número R-AAAA-NNNNNN con el año de registro y estado REGISTRADA")
    void debeAsignarNumeroConFormatoYEstadoRegistrada() {
        ClaimRegistration registration = register("HOG-2025-01877", DANOS_AGUA, "2026-11-17T14:00-05:00", 3_200_000L);

        assertThat(registration.outcome()).isEqualTo(ClaimRegistration.Outcome.CREATED);
        assertThat(registration.claim().number()).isEqualTo("R-2026-000872");
        assertThat(registration.claim().status()).isEqualTo(ClaimStatus.REGISTRADA);
    }

    @Test
    @DisplayName("Si vuelven a llamar por el mismo daño devuelve la reclamación existente sin recalcular")
    void debeDevolverLaExistenteCuandoSeRegistraElMismoDano() {
        ClaimRegistration original = register("HOG-2026-00315", TERREMOTO, "2026-11-14T03:12-05:00", 6_800_000L);

        ClaimRegistration again = register("HOG-2026-00315", TERREMOTO, "2026-11-14T03:12:30-05:00", 9_000_000L);

        assertThat(again.outcome()).isEqualTo(ClaimRegistration.Outcome.ALREADY_REGISTERED);
        assertThat(again.claim().number()).isEqualTo(original.claim().number());
        assertThat(again.claim().deductible()).isEqualTo(6_800_000L);
        assertThat(claims.all()).hasSize(1);
    }

    @Test
    @DisplayName("La simulación calcula lo mismo que el registro pero no guarda")
    void debeSimularSinPersistir() {
        ClaimRegistration preview = useCase.execute(command("HOG-2026-00315", TERREMOTO, "2026-11-14T03:12-05:00",
                6_800_000L, null, null, null, true));

        assertThat(preview.outcome()).isEqualTo(ClaimRegistration.Outcome.SIMULATED);
        assertThat(preview.quote().deductible()).isEqualTo(6_800_000L);
        assertThat(preview.quote().conditionsVersion()).isEqualTo(1);
        assertThat(claims.all()).isEmpty();
    }

    @Test
    @DisplayName("Rechaza con 409 si las condiciones cambiaron desde la vista previa")
    void debeRechazarCuandoLaVersionDeCondicionesCambio() {
        conditions.put(new DeductibleCondition(DANOS_AGUA, DeductibleMethod.PORCENTAJE_PERDIDA, new BigDecimal("12.00"),
                1_000_000L, 2));

        assertThatThrownBy(() -> useCase.execute(command("HOG-2025-01877", DANOS_AGUA, "2026-11-17T14:00-05:00",
                3_200_000L, REPORTER, 1, null, false)))
                .isInstanceOf(ConflictException.class);
        assertThat(claims.all()).isEmpty();
    }

    @Test
    @DisplayName("Rechaza con 409 si el neto informado ya no coincide (otro registro consumió el deducible del evento)")
    void debeRechazarCuandoElNetoInformadoYaNoCoincide() {
        register("HOG-2026-00315", TERREMOTO, "2026-11-14T03:12-05:00", 6_800_000L);
        Reporter otherReporter = new Reporter(DocumentType.CC, "63541287", "Otro", "3157782140");

        assertThatThrownBy(() -> useCase.execute(command("HOG-2026-00315", TERREMOTO, "2026-11-16T21:40-05:00",
                4_500_000L, otherReporter, 1, 0L, false)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Rechaza una ocurrencia posterior al momento del registro")
    void debeRechazarOcurrenciaFutura() {
        assertThatThrownBy(() -> register("HOG-2025-01877", INCENDIO, "2026-11-19T10:01-05:00", 3_000_000L))
                .isInstanceOf(InvalidFieldException.class)
                .extracting("field").isEqualTo("fechaHoraOcurrencia");
    }

    @Test
    @DisplayName("Rechaza una póliza inexistente")
    void debeRechazarPolizaInexistente() {
        assertThatThrownBy(() -> register("HOG-2026-99999", INCENDIO, "2026-11-17T14:00-05:00", 3_000_000L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Rechaza una ocurrencia fuera de la vigencia de la póliza")
    void debeRechazarOcurrenciaFueraDeVigencia() {
        assertThatThrownBy(() -> register("HOG-2026-00902", INCENDIO, "2026-05-09T23:59-05:00", 3_000_000L))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("fuera del período de cobertura");
    }

    @Test
    @DisplayName("Al registrar exige reportante")
    void debeExigirReportanteAlRegistrar() {
        assertThatThrownBy(() -> useCase.execute(command("HOG-2025-01877", INCENDIO, "2026-11-17T14:00-05:00",
                3_000_000L, null, null, null, false)))
                .isInstanceOf(InvalidFieldException.class)
                .extracting("field").isEqualTo("reportante");
    }

    private ClaimRegistration register(String policy, Coverage coverage, String occurredAt, long loss) {
        return useCase.execute(command(policy, coverage, occurredAt, loss, REPORTER, null, null, false));
    }

    private static RegisterClaimCommand command(String policy, Coverage coverage, String occurredAt, long loss,
                                                Reporter reporter, Integer version, Long informedNet, boolean simulate) {
        return new RegisterClaimCommand(policy, coverage, OffsetDateTime.parse(occurredAt), loss,
                "Daño reportado en la llamada.", reporter, version, informedNet, "asesor-001", simulate);
    }
}
