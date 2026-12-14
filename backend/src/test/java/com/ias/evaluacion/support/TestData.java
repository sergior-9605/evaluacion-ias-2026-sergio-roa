package com.ias.evaluacion.support;

import com.ias.evaluacion.domain.model.deductible.DeductibleCondition;
import com.ias.evaluacion.domain.model.deductible.DeductibleMethod;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.model.policy.PolicyType;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static com.ias.evaluacion.domain.model.policy.Coverage.DANOS_AGUA;
import static com.ias.evaluacion.domain.model.policy.Coverage.HURTO;
import static com.ias.evaluacion.domain.model.policy.Coverage.INCENDIO;
import static com.ias.evaluacion.domain.model.policy.Coverage.TERREMOTO;

/** Datos de §4.1 del enunciado. Hora de referencia: 2026-11-19 10:00 hora de Colombia. */
public final class TestData {

    public static final Clock REFERENCE_CLOCK =
            Clock.fixed(Instant.parse("2026-11-19T15:00:00Z"), ZoneId.of("America/Bogota"));

    public static final Policy HOG_2026_00315 = policy("HOG-2026-00315", PolicyType.INDIVIDUAL, 380_000_000L,
            Set.of(INCENDIO, TERREMOTO, DANOS_AGUA), "2026-03-01", "2027-02-28");
    public static final Policy HOG_2025_01877 = policy("HOG-2025-01877", PolicyType.INDIVIDUAL, 520_000_000L,
            Set.of(INCENDIO, TERREMOTO, DANOS_AGUA, HURTO), "2025-12-15", "2026-12-14");
    public static final Policy HOG_2026_00902 = policy("HOG-2026-00902", PolicyType.INDIVIDUAL, 245_000_000L,
            Set.of(INCENDIO, DANOS_AGUA, HURTO), "2026-05-10", "2027-05-09");
    public static final Policy COP_2024_00011 = policy("COP-2024-00011", PolicyType.COPROPIEDAD, 68_000_000_000L,
            Set.of(INCENDIO, TERREMOTO, DANOS_AGUA), "2026-01-01", "2026-12-31");

    private TestData() {
    }

    public static List<Policy> policies() {
        return List.of(HOG_2026_00315, HOG_2025_01877, HOG_2026_00902, COP_2024_00011);
    }

    public static List<DeductibleCondition> conditions() {
        return List.of(
                new DeductibleCondition(INCENDIO, DeductibleMethod.PORCENTAJE_PERDIDA, new BigDecimal("10.00"), 1_000_000L, 1),
                new DeductibleCondition(DANOS_AGUA, DeductibleMethod.PORCENTAJE_PERDIDA, new BigDecimal("10.00"), 1_000_000L, 1),
                new DeductibleCondition(HURTO, DeductibleMethod.PORCENTAJE_PERDIDA, new BigDecimal("15.00"), 1_000_000L, 1),
                new DeductibleCondition(TERREMOTO, DeductibleMethod.PORCENTAJE_VALOR_ASEGURADO_POR_EVENTO,
                        new BigDecimal("2.00"), 0L, 1));
    }

    private static Policy policy(String number, PolicyType type, long insuredValue, Set<Coverage> coverages,
                                 String start, String end) {
        return new Policy(UUID.nameUUIDFromBytes(number.getBytes()), number, type, "Inmueble", "Bucaramanga",
                insuredValue, coverages, LocalDate.parse(start), LocalDate.parse(end));
    }
}
