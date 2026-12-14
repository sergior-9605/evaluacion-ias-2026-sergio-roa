package com.ias.evaluacion.infrastructure.entrypoint.rest.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.text.Normalizer;
import java.util.regex.Pattern;

public class SafeTextValidator implements ConstraintValidator<SafeText, String> {

    private static final Pattern FORBIDDEN = Pattern.compile(
            "[<>]|javascript:|vbscript:|data:text/html|\\bon[a-z]+\\s*=|&#|%3c|%3e",
            Pattern.CASE_INSENSITIVE);

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        // NFKC convierte variantes Unicode (p. ej. "＜" de ancho completo) a su forma ASCII antes de evaluar.
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC);
        return !FORBIDDEN.matcher(normalized).find();
    }
}
