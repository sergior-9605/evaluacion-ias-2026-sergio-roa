package com.ias.evaluacion.infrastructure.persistence.repository;

import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.infrastructure.persistence.entity.DeductibleConditionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeductibleConditionJpaRepository extends JpaRepository<DeductibleConditionEntity, Coverage> {
}
