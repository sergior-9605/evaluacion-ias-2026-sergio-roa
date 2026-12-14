package com.ias.evaluacion.infrastructure.entrypoint.rest.dto;

import java.time.OffsetDateTime;

/** Respuesta de ?simular=true: lo que se registraría, sin guardar nada. */
public record DeductiblePreviewResponse(long deducibleAplicado, long valorNetoEstimado, int versionCondiciones,
                                        OffsetDateTime eventoSismicoInicio) {
}
