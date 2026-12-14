package com.ias.evaluacion.domain.model.deductible;

import java.time.OffsetDateTime;

/** Evento sísmico de una póliza: su inicio y el deducible ya aplicado a las reclamaciones registradas en él. */
public record SeismicEventTotal(OffsetDateTime start, long appliedDeductible) {
}
