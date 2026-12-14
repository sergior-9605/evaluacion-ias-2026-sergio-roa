package com.ias.evaluacion.domain.exception;

/** La solicitud es válida pero incumple una regla de negocio (422). */
public class BusinessRuleViolationException extends DomainException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
