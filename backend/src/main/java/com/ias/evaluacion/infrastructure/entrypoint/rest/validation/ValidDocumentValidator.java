package com.ias.evaluacion.infrastructure.entrypoint.rest.validation;

import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.ReporterRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidDocumentValidator implements ConstraintValidator<ValidDocument, ReporterRequest> {

    @Override
    public boolean isValid(ReporterRequest reporter, ConstraintValidatorContext context) {
        if (reporter == null || reporter.tipoDocumento() == null
                || reporter.numeroDocumento() == null || reporter.numeroDocumento().isBlank()) {
            return true; // @NotNull / @NotBlank de cada campo ya informan el faltante
        }
        if (reporter.tipoDocumento().accepts(reporter.numeroDocumento())) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(reporter.tipoDocumento().invalidMessage())
                .addPropertyNode("numeroDocumento")
                .addConstraintViolation();
        return false;
    }
}
