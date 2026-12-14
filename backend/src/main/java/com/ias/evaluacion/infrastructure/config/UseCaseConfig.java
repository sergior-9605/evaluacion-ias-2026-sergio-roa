package com.ias.evaluacion.infrastructure.config;

import com.ias.evaluacion.application.usecase.GetPolicyClaimsUseCase;
import com.ias.evaluacion.application.usecase.RegisterClaimUseCase;
import com.ias.evaluacion.domain.model.deductible.DeductibleCalculator;
import com.ias.evaluacion.domain.model.deductible.LossPercentageDeductibleStrategy;
import com.ias.evaluacion.domain.model.deductible.SeismicEventDeductibleStrategy;
import com.ias.evaluacion.domain.model.shared.BusinessTime;
import com.ias.evaluacion.domain.port.ClaimRepository;
import com.ias.evaluacion.domain.port.DeductibleConditionRepository;
import com.ias.evaluacion.domain.port.PolicyRepository;
import com.ias.evaluacion.domain.port.UnitOfWork;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.system(BusinessTime.ZONE);
    }

    /** Registro de estrategias por método de cálculo: agregar un método nuevo es agregar una estrategia aquí. */
    @Bean
    public DeductibleCalculator deductibleCalculator(DeductibleConditionRepository conditionRepository,
                                                     ClaimRepository claimRepository) {
        return new DeductibleCalculator(conditionRepository, List.of(
                new LossPercentageDeductibleStrategy(),
                new SeismicEventDeductibleStrategy(claimRepository)));
    }

    @Bean
    public RegisterClaimUseCase registerClaimUseCase(PolicyRepository policyRepository, ClaimRepository claimRepository,
                                                     DeductibleCalculator deductibleCalculator, UnitOfWork unitOfWork,
                                                     Clock clock) {
        return new RegisterClaimUseCase(policyRepository, claimRepository, deductibleCalculator, unitOfWork, clock);
    }

    @Bean
    public GetPolicyClaimsUseCase getPolicyClaimsUseCase(PolicyRepository policyRepository,
                                                         ClaimRepository claimRepository) {
        return new GetPolicyClaimsUseCase(policyRepository, claimRepository);
    }
}
