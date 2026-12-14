package com.ias.evaluacion.domain.model.claim;

/**
 * Mensajes de validación del registro de reclamaciones. Fuente única para el servidor (DTO y dominio);
 * el cliente Angular debe usar exactamente los mismos textos.
 */
public final class ClaimMessages {

    public static final String COVERAGE_REQUIRED = "El amparo es obligatorio.";
    public static final String OCCURRENCE_REQUIRED = "La fecha y hora de ocurrencia es obligatoria.";
    public static final String OCCURRENCE_IN_FUTURE = "La fecha y hora de ocurrencia no puede ser posterior al momento del registro.";
    public static final String LOSS_REQUIRED = "El valor estimado de la pérdida es obligatorio.";
    public static final String LOSS_POSITIVE = "El valor estimado de la pérdida debe ser mayor que cero.";
    public static final String LOSS_MAX = "El valor estimado de la pérdida no puede superar 1.000.000.000.000.";
    public static final String DESCRIPTION_REQUIRED = "La descripción es obligatoria.";
    public static final String DESCRIPTION_LENGTH = "La descripción admite máximo 500 caracteres.";
    public static final String REPORTER_REQUIRED = "Los datos del reportante son obligatorios.";
    public static final String DOCUMENT_TYPE_REQUIRED = "El tipo de documento es obligatorio.";
    public static final String DOCUMENT_NUMBER_REQUIRED = "El número de documento es obligatorio.";
    public static final String DOCUMENT_CC = "La cédula de ciudadanía debe tener entre 6 y 10 dígitos.";
    public static final String DOCUMENT_CE = "La cédula de extranjería debe tener entre 6 y 10 dígitos.";
    public static final String DOCUMENT_NIT = "El NIT debe tener 9 dígitos y el dígito de verificación.";
    public static final String DOCUMENT_PA = "El pasaporte debe tener entre 6 y 9 caracteres alfanuméricos.";
    public static final String NAME_REQUIRED = "El nombre del reportante es obligatorio.";
    public static final String NAME_LENGTH = "El nombre del reportante admite máximo 120 caracteres.";
    public static final String PHONE_REQUIRED = "El teléfono es obligatorio.";
    public static final String PHONE_FORMAT = "El teléfono debe ser un celular colombiano de 10 dígitos que empiece por 3.";
    public static final String UNSAFE_TEXT = "El texto contiene caracteres o patrones no permitidos.";
    public static final String CONDITIONS_VERSION_POSITIVE = "La versión de condiciones debe ser mayor que cero.";
    public static final String INFORMED_NET_NOT_NEGATIVE = "El valor neto informado no puede ser negativo.";

    private ClaimMessages() {
    }
}
