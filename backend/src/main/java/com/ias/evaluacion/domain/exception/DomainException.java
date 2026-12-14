package com.ias.evaluacion.domain.exception;

/** Error de negocio. Su mensaje es seguro para mostrar al cliente: nunca incluye datos enviados por el usuario. */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }
}
