package com.ias.evaluacion.infrastructure.entrypoint.rest.dto;

import com.ias.evaluacion.domain.model.claim.ClaimStatus;

import java.time.OffsetDateTime;

/** 201 (creada) o 200 (el mismo daño ya estaba registrado: se devuelve la existente). */
public record RegisteredClaimResponse(String numeroReclamacion, ClaimStatus estado, long deducibleAplicado,
                                      long valorNetoEstimado, int versionCondiciones,
                                      OffsetDateTime eventoSismicoInicio) {
}
