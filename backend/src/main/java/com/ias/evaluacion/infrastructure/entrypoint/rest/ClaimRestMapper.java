package com.ias.evaluacion.infrastructure.entrypoint.rest;

import com.ias.evaluacion.application.usecase.ClaimRegistration;
import com.ias.evaluacion.application.usecase.PolicyClaims;
import com.ias.evaluacion.application.usecase.RegisterClaimCommand;
import com.ias.evaluacion.domain.exception.InvalidFieldException;
import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.deductible.DeductibleQuote;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.model.shared.PageResult;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.DeductiblePreviewResponse;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.PolicyClaimsResponse;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.PolicyClaimsResponse.ClaimPage;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.PolicyClaimsResponse.ClaimSummary;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.PolicyClaimsResponse.MaskedReporter;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.PolicyClaimsResponse.PolicySummary;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.RegisterClaimRequest;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.RegisteredClaimResponse;
import com.ias.evaluacion.infrastructure.entrypoint.rest.dto.ReporterRequest;

final class ClaimRestMapper {

    private ClaimRestMapper() {
    }

    static RegisterClaimCommand toCommand(String policyNumber, RegisterClaimRequest request, String advisorId,
                                          boolean simulate) {
        return new RegisterClaimCommand(policyNumber, request.amparo(), request.fechaHoraOcurrencia(),
                request.valorEstimadoPerdida(), request.descripcion(), toReporter(request.reportante(), simulate),
                request.versionCondiciones(), request.valorNetoInformado(), advisorId, simulate);
    }

    /**
     * En la vista previa el reportante puede estar a medio diligenciar: si aún no es válido se ignora
     * (solo sirve para detectar que el daño ya estaba registrado). Al guardar es obligatorio y se valida.
     */
    private static Reporter toReporter(ReporterRequest request, boolean simulate) {
        if (request == null) {
            return null;
        }
        try {
            return new Reporter(request.tipoDocumento(), request.numeroDocumento(), request.nombre(), request.telefono());
        } catch (InvalidFieldException e) {
            if (simulate) {
                return null;
            }
            throw e;
        }
    }

    static RegisteredClaimResponse toResponse(ClaimRegistration registration) {
        Claim claim = registration.claim();
        return new RegisteredClaimResponse(claim.number(), claim.status(), claim.deductible(), claim.netValue(),
                claim.conditionsVersion(), claim.seismicEventStart());
    }

    static DeductiblePreviewResponse toPreview(DeductibleQuote quote) {
        return new DeductiblePreviewResponse(quote.deductible(), quote.netValue(), quote.conditionsVersion(),
                quote.seismicEventStart());
    }

    static PolicyClaimsResponse toResponse(PolicyClaims policyClaims) {
        Policy policy = policyClaims.policy();
        PolicySummary summary = new PolicySummary(policy.number(), policy.type(), policy.property(), policy.city(),
                policy.insuredValue(), policy.coverages(), policy.coverageStart(), policy.coverageEnd());
        PageResult<ClaimSummary> page = policyClaims.claims().map(ClaimRestMapper::toSummary);
        return new PolicyClaimsResponse(summary,
                new ClaimPage(page.items(), page.page(), page.size(), page.totalElements(), page.totalPages()));
    }

    private static ClaimSummary toSummary(Claim claim) {
        Reporter reporter = claim.reporter();
        return new ClaimSummary(claim.number(), claim.coverage(), claim.occurredAt(), claim.estimatedLoss(),
                claim.deductible(), claim.netValue(), claim.status(),
                new MaskedReporter(reporter.documentType(), reporter.maskedDocumentNumber(), reporter.name(),
                        reporter.maskedPhone()));
    }
}
