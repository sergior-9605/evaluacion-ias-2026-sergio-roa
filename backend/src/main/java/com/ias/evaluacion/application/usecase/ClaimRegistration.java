package com.ias.evaluacion.application.usecase;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.deductible.DeductibleQuote;

/** Resultado del registro. {@code claim} es null en una simulación. */
public record ClaimRegistration(Outcome outcome, Claim claim, DeductibleQuote quote) {

    public enum Outcome {
        CREATED,
        ALREADY_REGISTERED,
        SIMULATED
    }

    static ClaimRegistration created(Claim claim) {
        return new ClaimRegistration(Outcome.CREATED, claim, claim.quote());
    }

    static ClaimRegistration alreadyRegistered(Claim claim) {
        return new ClaimRegistration(Outcome.ALREADY_REGISTERED, claim, claim.quote());
    }

    static ClaimRegistration simulated(DeductibleQuote quote) {
        return new ClaimRegistration(Outcome.SIMULATED, null, quote);
    }
}
