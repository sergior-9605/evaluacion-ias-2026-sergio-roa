package com.ias.evaluacion.infrastructure.entrypoint.rest.dto;

import com.ias.evaluacion.domain.model.claim.ClaimMessages;
import com.ias.evaluacion.domain.model.claim.DocumentType;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.OnRegistration;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.SafeText;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.ValidDocument;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Reportante en la solicitud. Los nombres de los campos son los del contrato (§4.2). */
@ValidDocument(groups = OnRegistration.class)
public record ReporterRequest(
        @NotNull(message = ClaimMessages.DOCUMENT_TYPE_REQUIRED, groups = OnRegistration.class)
        DocumentType tipoDocumento,

        @NotBlank(message = ClaimMessages.DOCUMENT_NUMBER_REQUIRED, groups = OnRegistration.class)
        @SafeText(groups = OnRegistration.class)
        String numeroDocumento,

        @NotBlank(message = ClaimMessages.NAME_REQUIRED, groups = OnRegistration.class)
        @Size(max = Reporter.NAME_MAX_LENGTH, message = ClaimMessages.NAME_LENGTH, groups = OnRegistration.class)
        @SafeText(groups = OnRegistration.class)
        String nombre,

        @NotBlank(message = ClaimMessages.PHONE_REQUIRED, groups = OnRegistration.class)
        @Pattern(regexp = Reporter.PHONE_PATTERN, message = ClaimMessages.PHONE_FORMAT, groups = OnRegistration.class)
        String telefono) {

    @Override
    public String toString() {
        return "ReporterRequest[" + tipoDocumento + "]";
    }
}
