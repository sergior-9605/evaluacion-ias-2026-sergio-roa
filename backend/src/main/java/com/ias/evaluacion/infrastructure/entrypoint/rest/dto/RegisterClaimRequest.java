package com.ias.evaluacion.infrastructure.entrypoint.rest.dto;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.ClaimMessages;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.OnRegistration;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.SafeText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Cuerpo de POST /polizas/{numeroPoliza}/reclamaciones. Ampliación del contrato: {@code versionCondiciones} y
 * {@code valorNetoInformado} (opcionales) llevan lo que el asesor vio en la vista previa; si al guardar no coincide → 409.
 */
public record RegisterClaimRequest(
        @NotNull(message = ClaimMessages.COVERAGE_REQUIRED)
        Coverage amparo,

        @NotNull(message = ClaimMessages.OCCURRENCE_REQUIRED)
        @Schema(example = "2026-11-14T03:12:00-05:00")
        OffsetDateTime fechaHoraOcurrencia,

        @NotNull(message = ClaimMessages.LOSS_REQUIRED)
        @Positive(message = ClaimMessages.LOSS_POSITIVE)
        @Max(value = 1_000_000_000_000L, message = ClaimMessages.LOSS_MAX)
        Long valorEstimadoPerdida,

        @NotBlank(message = ClaimMessages.DESCRIPTION_REQUIRED, groups = OnRegistration.class)
        @Size(max = Claim.DESCRIPTION_MAX_LENGTH, message = ClaimMessages.DESCRIPTION_LENGTH)
        @SafeText
        String descripcion,

        @NotNull(message = ClaimMessages.REPORTER_REQUIRED, groups = OnRegistration.class)
        @Valid
        ReporterRequest reportante,

        @Positive(message = ClaimMessages.CONDITIONS_VERSION_POSITIVE)
        Integer versionCondiciones,

        @PositiveOrZero(message = ClaimMessages.INFORMED_NET_NOT_NEGATIVE)
        Long valorNetoInformado) {
}
