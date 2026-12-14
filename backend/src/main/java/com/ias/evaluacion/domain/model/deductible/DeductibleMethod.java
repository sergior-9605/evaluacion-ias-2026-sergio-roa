package com.ias.evaluacion.domain.model.deductible;

/** Forma de calcular el deducible. Cada amparo tiene la suya en la tabla de condiciones. */
public enum DeductibleMethod {
    /** Porcentaje de la pérdida con un mínimo (INCENDIO, DANOS_AGUA, HURTO). */
    PORCENTAJE_PERDIDA,
    /** Porcentaje del valor asegurado, una sola vez por evento sísmico (TERREMOTO). */
    PORCENTAJE_VALOR_ASEGURADO_POR_EVENTO
}
