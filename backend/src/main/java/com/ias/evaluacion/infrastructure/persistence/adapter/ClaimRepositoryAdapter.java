package com.ias.evaluacion.infrastructure.persistence.adapter;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.deductible.SeismicEventTotal;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.shared.BusinessTime;
import com.ias.evaluacion.domain.model.shared.PageResult;
import com.ias.evaluacion.domain.port.ClaimRepository;
import com.ias.evaluacion.infrastructure.persistence.repository.ClaimJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ClaimRepositoryAdapter implements ClaimRepository {

    private static final Sort MOST_RECENT_FIRST = Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("number"));

    private final ClaimJpaRepository jpaRepository;
    private final EntityManager entityManager;

    @Override
    public Optional<Claim> findSameDamage(UUID policyId, Coverage coverage, OffsetDateTime occurredAt, Reporter reporter) {
        return jpaRepository.findSameDamage(policyId, coverage, occurredAt, reporter.documentType(), reporter.documentNumber())
                .map(PersistenceMapper::toDomain);
    }

    @Override
    public List<SeismicEventTotal> findSeismicEventTotals(UUID policyId, OffsetDateTime from, OffsetDateTime to) {
        return jpaRepository.findSeismicEventTotals(policyId, from, to).stream()
                .map(row -> new SeismicEventTotal(BusinessTime.toBusinessZone(row.start()), row.appliedDeductible()))
                .toList();
    }

    @Override
    public long nextNumberSequence() {
        return jpaRepository.nextNumberSequence();
    }

    /** persist (no merge: el id lo asigna el dominio) y flush para que una violación de constraint salga aquí. */
    @Override
    public Claim save(Claim claim) {
        entityManager.persist(PersistenceMapper.toEntity(claim));
        entityManager.flush();
        return claim;
    }

    @Override
    public PageResult<Claim> findByPolicy(UUID policyId, int page, int size) {
        Page<Claim> result = jpaRepository.findByPolicyId(policyId, PageRequest.of(page, size, MOST_RECENT_FIRST))
                .map(PersistenceMapper::toDomain);
        return new PageResult<>(result.getContent(), page, size, result.getTotalElements());
    }
}
