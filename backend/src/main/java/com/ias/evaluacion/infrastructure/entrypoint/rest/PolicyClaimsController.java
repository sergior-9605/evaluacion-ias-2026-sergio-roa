package com.ias.evaluacion.infrastructure.entrypoint.rest;

import com.ias.evaluacion.application.usecase.ClaimRegistration;
import com.ias.evaluacion.application.usecase.GetPolicyClaimsUseCase;
import com.ias.evaluacion.application.usecase.RegisterClaimUseCase;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.DeductiblePreviewResponse;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.PolicyClaimsResponse;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.RegisterClaimRequest;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.RegisteredClaimResponse;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.OnRegistration;
import com.ias.evaluacion.infrastructure.entrypoint.rest.validation.SafeText;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * Contrato §4.2 (sin prefijo /api/v1, para respetar el contrato dado). Las respuestas llevan
 * {@code Cache-Control: no-store} porque incluyen datos personales.
 */
@RestController
@RequestMapping("/polizas/{numeroPoliza}/reclamaciones")
@RequiredArgsConstructor
@Tag(name = "Reclamaciones", description = "Registro y consulta de reclamaciones de una póliza")
public class PolicyClaimsController {

    static final String POLICY_NUMBER_PATTERN = "^[A-Z]{3}-\\d{4}-\\d{5}$";
    static final String POLICY_NUMBER_MESSAGE = "El número de póliza no tiene un formato válido.";
    static final String ADVISOR_HEADER = "X-Asesor-Id";

    private final RegisterClaimUseCase registerClaimUseCase;
    private final GetPolicyClaimsUseCase getPolicyClaimsUseCase;
    private final Validator validator;

    @PostMapping
    @Operation(summary = "Registra una reclamación o, con simular=true, calcula deducible y neto sin guardar")
    @ApiResponse(responseCode = "201", description = "Reclamación registrada",
            content = @Content(schema = @Schema(implementation = RegisteredClaimResponse.class)))
    @ApiResponse(responseCode = "200", description = "El mismo daño ya estaba registrado (se devuelve la existente) "
            + "o vista previa (simular=true)",
            content = @Content(schema = @Schema(oneOf = {RegisteredClaimResponse.class, DeductiblePreviewResponse.class})))
    @ApiResponse(responseCode = "400", description = "Datos inválidos, con la lista de campos y su mensaje")
    @ApiResponse(responseCode = "404", description = "La póliza no existe")
    @ApiResponse(responseCode = "409", description = "Las condiciones o el valor neto cambiaron desde la vista previa")
    @ApiResponse(responseCode = "422", description = "La póliza no cubre la reclamación (motivo en detail)")
    public ResponseEntity<Object> register(
            @PathVariable("numeroPoliza") @SafeText @Pattern(regexp = POLICY_NUMBER_PATTERN, message = POLICY_NUMBER_MESSAGE)
            String policyNumber,
            @Parameter(description = "true: solo calcula, no guarda")
            @RequestParam(name = "simular", defaultValue = "false") boolean simulate,
            @Parameter(description = "Asesor autenticado (simulado)")
            @RequestHeader(ADVISOR_HEADER)
            @NotBlank(message = "El identificador del asesor es obligatorio.")
            @Size(max = 50, message = "El identificador del asesor admite máximo 50 caracteres.")
            @SafeText String advisorId,
            @RequestBody RegisterClaimRequest request) {
        validate(request, simulate);
        ClaimRegistration registration = registerClaimUseCase.execute(
                ClaimRestMapper.toCommand(policyNumber, request, advisorId, simulate));

        if (simulate) {
            return noStore(HttpStatus.OK).body(ClaimRestMapper.toPreview(registration.quote()));
        }
        HttpStatus status = registration.outcome() == ClaimRegistration.Outcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return noStore(status).body(ClaimRestMapper.toResponse(registration));
    }

    @GetMapping
    @Operation(summary = "Resumen de la póliza y sus reclamaciones recientes, paginadas (ocurrencia descendente)")
    @ApiResponse(responseCode = "200", description = "Resumen y página de reclamaciones")
    @ApiResponse(responseCode = "400", description = "Parámetros inválidos")
    @ApiResponse(responseCode = "404", description = "La póliza no existe")
    public ResponseEntity<PolicyClaimsResponse> list(
            @PathVariable("numeroPoliza") @SafeText @Pattern(regexp = POLICY_NUMBER_PATTERN, message = POLICY_NUMBER_MESSAGE)
            String policyNumber,
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "La página debe ser mayor o igual a 0.")
            @Max(value = 10_000, message = "La página no puede superar 10000.") int page,
            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "El tamaño de página debe estar entre 1 y 50.")
            @Max(value = 50, message = "El tamaño de página debe estar entre 1 y 50.") int size) {
        PolicyClaimsResponse body = ClaimRestMapper.toResponse(getPolicyClaimsUseCase.execute(policyNumber, page, size));
        return noStore(HttpStatus.OK).body(body);
    }

    /** La vista previa valida solo lo necesario para calcular; el registro valida además descripción y reportante. */
    private void validate(RegisterClaimRequest request, boolean simulate) {
        Set<ConstraintViolation<RegisterClaimRequest>> violations = simulate
                ? validator.validate(request, Default.class)
                : validator.validate(request, Default.class, OnRegistration.class);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    private static ResponseEntity.BodyBuilder noStore(HttpStatus status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore());
    }
}
