package com.ias.evaluacion.infrastructure.persistence.adapter;

import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.Reporter;
import com.ias.evaluacion.domain.model.deductible.DeductibleCondition;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.model.shared.BusinessTime;
import com.ias.evaluacion.infrastructure.persistence.entity.ClaimEntity;
import com.ias.evaluacion.infrastructure.persistence.entity.DeductibleConditionEntity;
import com.ias.evaluacion.infrastructure.persistence.entity.PolicyEntity;
import com.ias.evaluacion.infrastructure.persistence.entity.ReporterEmbeddable;

/** Traduce entre entidades JPA y modelo de dominio. Las fechas se devuelven en hora de Colombia. */
final class PersistenceMapper {

    private PersistenceMapper() {
    }

    static Policy toDomain(PolicyEntity entity) {
        return new Policy(entity.getId(), entity.getNumber(), entity.getType(), entity.getProperty(), entity.getCity(),
                entity.getInsuredValue(), entity.getCoverages(), entity.getCoverageStart(), entity.getCoverageEnd());
    }

    static Claim toDomain(ClaimEntity entity) {
        ReporterEmbeddable reporter = entity.getReporter();
        return new Claim(entity.getId(), entity.getNumber(), entity.getPolicyId(), entity.getCoverage(),
                BusinessTime.toBusinessZone(entity.getOccurredAt()), entity.getEstimatedLoss(), entity.getDescription(),
                new Reporter(reporter.getDocumentType(), reporter.getDocumentNumber(), reporter.getName(), reporter.getPhone()),
                entity.getDeductible(), entity.getNetValue(), entity.getStatus(),
                BusinessTime.toBusinessZone(entity.getSeismicEventStart()), entity.getConditionsVersion(),
                entity.getAdvisorId(), BusinessTime.toBusinessZone(entity.getRegisteredAt()));
    }

    static ClaimEntity toEntity(Claim claim) {
        Reporter reporter = claim.reporter();
        return new ClaimEntity(claim.id(), claim.number(), claim.policyId(), claim.coverage(), claim.occurredAt(),
                claim.estimatedLoss(), claim.deductible(), claim.netValue(), claim.description(), claim.status(),
                claim.seismicEventStart(), claim.conditionsVersion(),
                new ReporterEmbeddable(reporter.documentType(), reporter.documentNumber(), reporter.name(), reporter.phone()),
                claim.advisorId(), claim.registeredAt());
    }

    static DeductibleCondition toDomain(DeductibleConditionEntity entity) {
        return new DeductibleCondition(entity.getCoverage(), entity.getMethod(), entity.getPercentage(),
                entity.getMinimum(), entity.getVersion());
    }
}
