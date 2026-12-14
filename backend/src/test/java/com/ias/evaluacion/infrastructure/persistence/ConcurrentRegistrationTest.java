package com.ias.evaluacion.infrastructure.persistence;

import com.ias.evaluacion.application.usecase.ClaimRegistration;
import com.ias.evaluacion.application.usecase.RegisterClaimCommand;
import com.ias.evaluacion.application.usecase.RegisterClaimUseCase;
import com.ias.evaluacion.domain.model.claim.DocumentType;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.support.IntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Sin @Transactional: cada registro confirma su propia transacción, como en producción. */
@IntegrationTest
@DisplayName("Concurrencia: el deducible de un evento sísmico no se consume dos veces")
class ConcurrentRegistrationTest {

    private static final String POLICY = "COP-2025-00004"; // 2 % de 31.500.000.000 = 630.000.000 por evento
    private static final String ADVISOR = "prueba-concurrencia";

    @Autowired
    private RegisterClaimUseCase useCase;

    @Autowired
    private JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM reclamacion WHERE asesor_id = ?", ADVISOR);
    }

    @Test
    @DisplayName("Dos registros simultáneos del mismo evento suman exactamente el deducible del evento")
    void debeSerializarRegistrosSimultaneosDeLaMismaPoliza() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<ClaimRegistration> first = executor.submit(registerAfter(start, "2026-11-15T10:00-05:00", "900123456-1"));
            Future<ClaimRegistration> second = executor.submit(registerAfter(start, "2026-11-15T10:05-05:00", "900123456-2"));
            start.countDown();

            List<ClaimRegistration> results = List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));

            long totalDeductible = results.stream().mapToLong(r -> r.claim().deductible()).sum();
            assertThat(totalDeductible).isEqualTo(630_000_000L);
            assertThat(results).extracting(r -> r.claim().deductible())
                    .containsExactlyInAnyOrder(400_000_000L, 230_000_000L);
        } finally {
            executor.shutdownNow();
        }
    }

    private Callable<ClaimRegistration> registerAfter(CountDownLatch start, String occurredAt, String nit) {
        return () -> {
            start.await();
            return useCase.execute(new RegisterClaimCommand(POLICY, Coverage.TERREMOTO, OffsetDateTime.parse(occurredAt),
                    400_000_000L, "Daños estructurales en zonas comunes.",
                    new Reporter(DocumentType.NIT, nit, "Administración", "3001234567"),
                    null, null, ADVISOR, false));
        };
    }
}
