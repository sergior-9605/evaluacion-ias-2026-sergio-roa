package com.ias.evaluacion.infrastructure.persistence.repository;

import java.time.OffsetDateTime;

/** Proyección de la suma de deducible por evento sísmico. */
public record SeismicEventRow(OffsetDateTime start, Long appliedDeductible) {
}
