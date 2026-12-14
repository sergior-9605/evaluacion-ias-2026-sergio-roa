package com.ias.evaluacion.domain.model.policy;

import com.ias.evaluacion.domain.exception.BusinessRuleViolationException;
import com.ias.evaluacion.domain.model.shared.BusinessTime;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Póliza de hogar (individual o de copropiedad) con sus amparos y su período de cobertura. */
public record Policy(UUID id, String number, PolicyType type, String property, String city, long insuredValue,
                     Set<Coverage> coverages, LocalDate coverageStart, LocalDate coverageEnd) {

    public Policy {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(coverageStart, "coverageStart");
        Objects.requireNonNull(coverageEnd, "coverageEnd");
        if (coverages == null || coverages.isEmpty()) {
            throw new IllegalArgumentException("La póliza debe tener al menos un amparo");
        }
        if (insuredValue <= 0) {
            throw new IllegalArgumentException("El valor asegurado debe ser positivo");
        }
        coverages = Collections.unmodifiableSet(EnumSet.copyOf(coverages));
    }

    /**
     * Verifica que la póliza cubra la reclamación: el amparo debe estar contratado y la ocurrencia debe caer
     * entre las 00:00 del inicio de vigencia y las 23:59 del fin de vigencia (hora de Colombia).
     */
    public void ensureCovers(Coverage coverage, OffsetDateTime occurredAt) {
        if (!coverages.contains(coverage)) {
            throw new BusinessRuleViolationException("La póliza no tiene contratado el amparo " + coverage + ".");
        }
        if (!isWithinCoveragePeriod(occurredAt)) {
            throw new BusinessRuleViolationException("La fecha de ocurrencia está fuera del período de cobertura de la póliza ("
                    + coverageStart + " a " + coverageEnd + ").");
        }
    }

    boolean isWithinCoveragePeriod(OffsetDateTime occurredAt) {
        ZonedDateTime instant = occurredAt.atZoneSameInstant(BusinessTime.ZONE);
        ZonedDateTime start = coverageStart.atStartOfDay(BusinessTime.ZONE);
        ZonedDateTime endExclusive = coverageEnd.plusDays(1).atStartOfDay(BusinessTime.ZONE);
        return !instant.isBefore(start) && instant.isBefore(endExclusive);
    }
}
