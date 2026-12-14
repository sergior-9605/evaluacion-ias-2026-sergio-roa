package com.ias.evaluacion.domain.port;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.deductible.SeismicEventTotal;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.shared.PageResult;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository {

    /** Reclamación del mismo daño: misma póliza, amparo, ocurrencia y documento del reportante. */
    Optional<Claim> findSameDamage(UUID policyId, Coverage coverage, OffsetDateTime occurredAt, Reporter reporter);

    /** Eventos sísmicos de la póliza cuyo inicio está en [from, to], con el deducible ya aplicado en cada uno. */
    List<SeismicEventTotal> findSeismicEventTotals(UUID policyId, OffsetDateTime from, OffsetDateTime to);

    long nextNumberSequence();

    Claim save(Claim claim);

    /** Reclamaciones de la póliza, de la ocurrencia más reciente a la más antigua. */
    PageResult<Claim> findByPolicy(UUID policyId, int page, int size);
}
