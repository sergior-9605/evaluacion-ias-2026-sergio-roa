package com.ias.evaluacion.infrastructure.persistence.adapter;

import com.ias.evaluacion.domain.model.deductible.DeductibleCondition;
import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.port.DeductibleConditionRepository;
import com.ias.evaluacion.infrastructure.persistence.repository.DeductibleConditionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Lee la condición en cada cálculo (consulta por llave primaria): un ajuste del área técnica aplica de inmediato. */
@Repository
@RequiredArgsConstructor
public class DeductibleConditionRepositoryAdapter implements DeductibleConditionRepository {

    private final DeductibleConditionJpaRepository jpaRepository;

    @Override
    public Optional<DeductibleCondition> findByCoverage(Coverage coverage) {
        return jpaRepository.findById(coverage).map(PersistenceMapper::toDomain);
    }
}
