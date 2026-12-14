package com.ias.evaluacion.domain.model.claim;

import java.util.regex.Pattern;

/** Tipo de documento del reportante, con la regla de formato de su número. */
public enum DocumentType {
    CC("^\\d{6,10}$", ClaimMessages.DOCUMENT_CC),
    CE("^\\d{6,10}$", ClaimMessages.DOCUMENT_CE),
    NIT("^\\d{9}-?\\d$", ClaimMessages.DOCUMENT_NIT),
    PA("^[A-Za-z0-9]{6,9}$", ClaimMessages.DOCUMENT_PA);

    private final Pattern pattern;
    private final String invalidMessage;

    DocumentType(String regex, String invalidMessage) {
        this.pattern = Pattern.compile(regex);
        this.invalidMessage = invalidMessage;
    }

    public boolean accepts(String number) {
        return number != null && pattern.matcher(number).matches();
    }

    public String invalidMessage() {
        return invalidMessage;
    }

    /** Forma canónica para comparar: sin guion del dígito de verificación y en mayúsculas. */
    public String normalize(String number) {
        return number.replace("-", "").toUpperCase();
    }
}
