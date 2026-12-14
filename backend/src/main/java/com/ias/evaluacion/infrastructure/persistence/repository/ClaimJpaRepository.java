package com.ias.evaluacion.infrastructure.persistence.repository;

import com.ias.evaluacion.domain.model.claim.DocumentType;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.infrastructure.persistence.entity.ClaimEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimJpaRepository extends JpaRepository<ClaimEntity, UUID> {

    /** Una sola consulta por página (más el conteo); usa idx_reclamacion_poliza_ocurrencia. */
    Page<ClaimEntity> findByPolicyId(UUID policyId, Pageable pageable);

    @Query("""
            select c from ClaimEntity c
            where c.policyId = :policyId and c.coverage = :coverage and c.occurredAt = :occurredAt
              and c.reporter.documentType = :documentType and c.reporter.documentNumber = :documentNumber
            """)
    Optional<ClaimEntity> findSameDamage(@Param("policyId") UUID policyId, @Param("coverage") Coverage coverage,
                                         @Param("occurredAt") OffsetDateTime occurredAt,
                                         @Param("documentType") DocumentType documentType,
                                         @Param("documentNumber") String documentNumber);

    @Query("""
            select new com.ias.evaluacion.infrastructure.persistence.repository.SeismicEventRow(
                c.seismicEventStart, sum(c.deductible))
            from ClaimEntity c
            where c.policyId = :policyId and c.seismicEventStart between :from and :to
            group by c.seismicEventStart
            """)
    List<SeismicEventRow> findSeismicEventTotals(@Param("policyId") UUID policyId,
                                                 @Param("from") OffsetDateTime from,
                                                 @Param("to") OffsetDateTime to);

    @Query(value = "select nextval('seq_numero_reclamacion')", nativeQuery = true)
    long nextNumberSequence();
}
