package com.ias.evaluacion.domain.model.deductible;

import com.ias.evaluacion.domain.model.policy.Policy;

import java.time.OffsetDateTime;

/** Datos que necesita una estrategia para calcular el deducible. */
public record DeductibleRequest(Policy policy, DeductibleCondition condition, OffsetDateTime occurredAt,
                                long estimatedLoss) {
}
