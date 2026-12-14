package com.ias.evaluacion.domain.model.deductible;

/** Estrategia de cálculo de deducible. Se elige por el método configurado para el amparo. */
public interface DeductibleStrategy {

    DeductibleMethod method();

    DeductibleQuote quote(DeductibleRequest request);
}
