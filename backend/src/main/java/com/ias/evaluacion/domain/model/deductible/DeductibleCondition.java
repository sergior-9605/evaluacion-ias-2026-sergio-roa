package com.ias.evaluacion.domain.model.deductible;

import com.ias.evaluacion.domain.model.policy.Coverage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Condición de deducible vigente para un amparo, leída de la tabla de configuración.
 * {@code version} cambia cada vez que el área técnica la ajusta.
 */
public record DeductibleCondition(Coverage coverage, DeductibleMethod method, BigDecimal percentage, long minimum,
                                  int version) {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public DeductibleCondition {
        Objects.requireNonNull(coverage, "coverage");
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(percentage, "percentage");
        if (percentage.signum() < 0 || percentage.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("El porcentaje debe estar entre 0 y 100");
        }
        if (minimum < 0 || version < 1) {
            throw new IllegalArgumentException("Mínimo y versión inválidos");
        }
    }

    /** Porcentaje de un valor en pesos, redondeado al peso (mitad hacia arriba). */
    public long percentageOf(long base) {
        return BigDecimal.valueOf(base).multiply(percentage)
                .divide(HUNDRED, 0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    /** Porcentaje del valor con el mínimo configurado. */
    public long percentageWithMinimum(long base) {
        return Math.max(percentageOf(base), minimum);
    }
}
