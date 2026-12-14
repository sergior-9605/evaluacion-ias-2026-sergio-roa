package com.ias.evaluacion.application.usecase;

import com.ias.evaluacion.domain.exception.ResourceNotFoundException;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.port.ClaimRepository;
import com.ias.evaluacion.domain.port.PolicyRepository;

/**
 * Resumen de la póliza y una página de sus reclamaciones más recientes (ocurrencia descendente).
 * Nunca carga todas las reclamaciones: una copropiedad puede tener más de 11.000. El deducible se lee
 * tal como quedó registrado; no se recalcula por reclamación.
 */
public class GetPolicyClaimsUseCase {

    private final PolicyRepository policyRepository;
    private final ClaimRepository claimRepository;

    public GetPolicyClaimsUseCase(PolicyRepository policyRepository, ClaimRepository claimRepository) {
        this.policyRepository = policyRepository;
        this.claimRepository = claimRepository;
    }

    public PolicyClaims execute(String policyNumber, int page, int size) {
        Policy policy = policyRepository.findByNumber(policyNumber)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una póliza con el número indicado."));
        return new PolicyClaims(policy, claimRepository.findByPolicy(policy.id(), page, size));
    }
}
