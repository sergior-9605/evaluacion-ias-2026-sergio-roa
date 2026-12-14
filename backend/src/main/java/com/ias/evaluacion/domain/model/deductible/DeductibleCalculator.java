package com.ias.evaluacion.domain.model.deductible;

import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.port.DeductibleConditionRepository;

import java.time.OffsetDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Calcula el deducible de una reclamación: lee la condición vigente del amparo (tabla de configuración,
 * sin caché para que un ajuste aplique de inmediato) y delega en la estrategia de su método.
 */
public final class DeductibleCalculator {

    private final DeductibleConditionRepository conditionRepository;
    private final Map<DeductibleMethod, DeductibleStrategy> strategies = new EnumMap<>(DeductibleMethod.class);

    public DeductibleCalculator(DeductibleConditionRepository conditionRepository, List<DeductibleStrategy> strategies) {
        this.conditionRepository = conditionRepository;
        strategies.forEach(strategy -> {
            if (this.strategies.putIfAbsent(strategy.method(), strategy) != null) {
                throw new IllegalArgumentException("Estrategia duplicada para " + strategy.method());
            }
        });
    }

    public DeductibleQuote quote(Policy policy, Coverage coverage, OffsetDateTime occurredAt, long estimatedLoss) {
        DeductibleCondition condition = conditionRepository.findByCoverage(coverage)
                .orElseThrow(() -> new IllegalStateException("No hay condición de deducible configurada para " + coverage));
        DeductibleStrategy strategy = strategies.get(condition.method());
        if (strategy == null) {
            throw new IllegalStateException("No hay estrategia para el método " + condition.method());
        }
        return strategy.quote(new DeductibleRequest(policy, condition, occurredAt, estimatedLoss));
    }
}
