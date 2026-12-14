package com.ias.evaluacion.infrastructure.entrypoint.rest.dto;

/** Error de un campo. Nunca incluye el valor recibido. */
public record FieldErrorResponse(String field, String message) {
}
