package com.ias.evaluacion.infrastructure.entrypoint.rest.validation;

import com.ias.evaluacion.domain.model.claim.ClaimMessages;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Rechaza texto con HTML, esquemas de script o entidades codificadas (anti-XSS). null es válido. */
@Documented
@Constraint(validatedBy = SafeTextValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeText {

    String message() default ClaimMessages.UNSAFE_TEXT;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
