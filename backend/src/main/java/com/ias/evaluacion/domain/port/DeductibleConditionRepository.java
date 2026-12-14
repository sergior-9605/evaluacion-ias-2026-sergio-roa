package com.ias.evaluacion.domain.port;

import com.ias.evaluacion.domain.model.deductible.DeductibleCondition;
import com.ias.evaluacion.domain.model.policy.Coverage;

import java.util.Optional;

public interface DeductibleConditionRepository {

    Optional<DeductibleCondition> findByCoverage(Coverage coverage);
}
