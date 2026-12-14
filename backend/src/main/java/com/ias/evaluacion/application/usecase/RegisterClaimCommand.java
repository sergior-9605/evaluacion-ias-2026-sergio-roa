package com.ias.evaluacion.application.usecase;

import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.policy.Coverage;

import java.time.OffsetDateTime;

/**
 * Datos para registrar (o simular) una reclamación.
 *
 * @param reporter                  obligatorio al registrar; en la simulación puede ser null
 * @param expectedConditionsVersion versión de condiciones que vio el asesor en la vista previa (opcional)
 * @param informedNetValue          valor neto que el asesor informó al asegurado (opcional)
 */
public record RegisterClaimCommand(String policyNumber, Coverage coverage, OffsetDateTime occurredAt,
                                   long estimatedLoss, String description, Reporter reporter,
                                   Integer expectedConditionsVersion, Long informedNetValue, String advisorId,
                                   boolean simulate) {
}
