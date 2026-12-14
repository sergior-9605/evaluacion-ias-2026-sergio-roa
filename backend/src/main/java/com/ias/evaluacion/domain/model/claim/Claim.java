package com.ias.evaluacion.domain.model.claim;

import com.ias.evaluacion.domain.exception.InvalidFieldException;
import com.ias.evaluacion.domain.model.deductible.DeductibleQuote;
import com.ias.evaluacion.domain.model.policy.Coverage;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Reclamación registrada. El deducible y el valor neto quedan fijos al registrarla: son el valor informado
 * al asegurado en la llamada y no se recalculan después.
 */
public record Claim(UUID id, String number, UUID policyId, Coverage coverage, OffsetDateTime occurredAt,
                    long estimatedLoss, String description, Reporter reporter, long deductible, long netValue,
                    ClaimStatus status, OffsetDateTime seismicEventStart, int conditionsVersion, String advisorId,
                    OffsetDateTime registeredAt) {

    public static final int DESCRIPTION_MAX_LENGTH = 500;

    public Claim {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(policyId, "policyId");
        Objects.requireNonNull(coverage, "coverage");
        Objects.requireNonNull(occurredAt, "occurredAt");
        Objects.requireNonNull(status, "status");
        if (reporter == null) {
            throw new InvalidFieldException("reportante", ClaimMessages.REPORTER_REQUIRED);
        }
        if (description == null || description.isBlank()) {
            throw new InvalidFieldException("descripcion", ClaimMessages.DESCRIPTION_REQUIRED);
        }
        if (description.length() > DESCRIPTION_MAX_LENGTH) {
            throw new InvalidFieldException("descripcion", ClaimMessages.DESCRIPTION_LENGTH);
        }
        if (estimatedLoss <= 0) {
            throw new InvalidFieldException("valorEstimadoPerdida", ClaimMessages.LOSS_POSITIVE);
        }
        if (deductible < 0 || netValue < 0 || deductible + netValue != estimatedLoss) {
            throw new IllegalArgumentException("Deducible y valor neto deben sumar la pérdida estimada");
        }
    }

    /** Crea una reclamación nueva en estado REGISTRADA con el deducible ya cotizado. */
    public static Claim register(String number, UUID policyId, Coverage coverage, OffsetDateTime occurredAt,
                                 long estimatedLoss, String description, Reporter reporter, DeductibleQuote quote,
                                 String advisorId, OffsetDateTime registeredAt) {
        return new Claim(UUID.randomUUID(), number, policyId, coverage, occurredAt, estimatedLoss,
                description == null ? null : description.strip(), reporter, quote.deductible(), quote.netValue(),
                ClaimStatus.REGISTRADA, quote.seismicEventStart(), quote.conditionsVersion(), advisorId, registeredAt);
    }

    /** Valores que se informaron al registrarla (no se recalculan). */
    public DeductibleQuote quote() {
        return new DeductibleQuote(deductible, netValue, seismicEventStart, conditionsVersion);
    }
}
