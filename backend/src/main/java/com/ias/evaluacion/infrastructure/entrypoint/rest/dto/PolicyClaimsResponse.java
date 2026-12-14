package com.ias.evaluacion.infrastructure.entrypoint.rest.dto;

import com.ias.evaluacion.domain.model.claim.ClaimStatus;
import com.ias.evaluacion.domain.model.claim.DocumentType;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.policy.PolicyType;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

/** Respuesta de GET /polizas/{numeroPoliza}/reclamaciones: resumen de la póliza y una página de reclamaciones. */
public record PolicyClaimsResponse(PolicySummary poliza, ClaimPage reclamaciones) {

    public record PolicySummary(String numero, PolicyType tipo, String inmueble, String ciudad,
                                long valorAseguradoInmueble, Set<Coverage> amparos, LocalDate inicioVigencia,
                                LocalDate finVigencia) {
    }

    public record ClaimPage(List<ClaimSummary> contenido, int pagina, int tamano, long totalElementos,
                            int totalPaginas) {
    }

    public record ClaimSummary(String numero, Coverage amparo, OffsetDateTime fechaHoraOcurrencia,
                               long valorEstimadoPerdida, long deducibleAplicado, long valorNetoEstimado,
                               ClaimStatus estado, MaskedReporter reportante) {
    }

    /** Documento y teléfono solo con los últimos 4 dígitos (Ley 1581 de 2012). */
    public record MaskedReporter(DocumentType tipoDocumento, String numeroDocumento, String nombre, String telefono) {
    }
}
