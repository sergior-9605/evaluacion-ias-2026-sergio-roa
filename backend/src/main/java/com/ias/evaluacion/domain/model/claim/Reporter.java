package com.ias.evaluacion.domain.model.claim;

import com.ias.evaluacion.domain.exception.InvalidFieldException;

import java.util.regex.Pattern;

/**
 * Persona que reporta el daño. Documento y teléfono son datos personales (Ley 1581 de 2012):
 * fuera del servidor solo se exponen enmascarados y {@link #toString()} nunca los muestra completos.
 */
public record Reporter(DocumentType documentType, String documentNumber, String name, String phone) {

    public static final String PHONE_PATTERN = "^3\\d{9}$";
    public static final int NAME_MAX_LENGTH = 120;
    private static final Pattern PHONE = Pattern.compile(PHONE_PATTERN);
    private static final String MASK = "******";
    private static final int VISIBLE_DIGITS = 4;

    public Reporter {
        if (documentType == null) {
            throw new InvalidFieldException("reportante.tipoDocumento", ClaimMessages.DOCUMENT_TYPE_REQUIRED);
        }
        if (!documentType.accepts(documentNumber)) {
            throw new InvalidFieldException("reportante.numeroDocumento", documentType.invalidMessage());
        }
        if (name == null || name.isBlank()) {
            throw new InvalidFieldException("reportante.nombre", ClaimMessages.NAME_REQUIRED);
        }
        if (name.strip().length() > NAME_MAX_LENGTH) {
            throw new InvalidFieldException("reportante.nombre", ClaimMessages.NAME_LENGTH);
        }
        if (phone == null || !PHONE.matcher(phone).matches()) {
            throw new InvalidFieldException("reportante.telefono", ClaimMessages.PHONE_FORMAT);
        }
        documentNumber = documentType.normalize(documentNumber);
        name = name.strip();
    }

    public String maskedDocumentNumber() {
        return mask(documentNumber);
    }

    public String maskedPhone() {
        return mask(phone);
    }

    /** Máscara de longitud fija: no revela cuántos dígitos tiene el dato. */
    static String mask(String value) {
        return MASK + value.substring(value.length() - VISIBLE_DIGITS);
    }

    @Override
    public String toString() {
        return "Reporter[" + documentType + " " + maskedDocumentNumber() + ", telefono " + maskedPhone() + "]";
    }
}
