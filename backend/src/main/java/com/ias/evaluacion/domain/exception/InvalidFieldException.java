package com.ias.evaluacion.domain.exception;

/** Un dato no cumple su regla de formato o de negocio (400). {@code field} usa el nombre del campo del contrato. */
public class InvalidFieldException extends DomainException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
