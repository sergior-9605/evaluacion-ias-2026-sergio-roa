package com.ias.evaluacion.domain.exception;

/** El recurso solicitado no existe (404). */
public class ResourceNotFoundException extends DomainException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
