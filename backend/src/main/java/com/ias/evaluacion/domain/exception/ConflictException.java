package com.ias.evaluacion.domain.exception;

/** La operación entra en conflicto con el estado actual (409). */
public class ConflictException extends DomainException {

    public ConflictException(String message) {
        super(message);
    }
}
