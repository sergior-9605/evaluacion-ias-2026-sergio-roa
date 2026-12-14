package com.ias.evaluacion.domain.model.deductible;

import java.time.OffsetDateTime;

/**
 * Resultado del cálculo: deducible aplicado, valor neto estimado, inicio del evento sísmico (solo TERREMOTO)
 * y versión de las condiciones usadas.
 */
public record DeductibleQuote(long deductible, long netValue, OffsetDateTime seismicEventStart, int conditionsVersion) {

    /** El deducible aplicado nunca supera la pérdida ni es negativo; el neto es max(0, pérdida − deducible). */
    public static DeductibleQuote of(long loss, long deductible, OffsetDateTime seismicEventStart, int conditionsVersion) {
        long applied = Math.max(0, Math.min(loss, deductible));
        return new DeductibleQuote(applied, loss - applied, seismicEventStart, conditionsVersion);
    }
}
