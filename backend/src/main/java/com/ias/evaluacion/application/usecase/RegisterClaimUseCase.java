package com.ias.evaluacion.application.usecase;

import com.ias.evaluacion.domain.exception.ConflictException;
import com.ias.evaluacion.domain.exception.InvalidFieldException;
import com.ias.evaluacion.domain.exception.ResourceNotFoundException;
import com.ias.evaluacion.domain.model.claim.Claim;
import com.ias.evaluacion.domain.model.claim.ClaimMessages;
import com.ias.evaluacion.domain.model.claim.ClaimNumber;
import com.ias.evaluacion.domain.model.deductible.DeductibleCalculator;
import com.ias.evaluacion.domain.model.deductible.DeductibleQuote;
import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.model.shared.BusinessTime;
import com.ias.evaluacion.domain.port.ClaimRepository;
import com.ias.evaluacion.domain.port.PolicyRepository;
import com.ias.evaluacion.domain.port.UnitOfWork;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Registra una reclamación durante la llamada, o la simula para mostrar el deducible antes de guardar.
 * <ol>
 *   <li>La ocurrencia no puede ser posterior al momento del registro (400).</li>
 *   <li>La póliza debe existir (404). Al registrar se bloquea (SELECT ... FOR UPDATE) para serializar los
 *       registros de la misma póliza y no consumir dos veces el deducible de un evento sísmico.</li>
 *   <li>Si el mismo daño ya está registrado (póliza, amparo, ocurrencia y documento) se devuelve la existente:
 *       el registro es idempotente y el valor ya informado no cambia.</li>
 *   <li>La póliza debe cubrir la reclamación: amparo contratado y ocurrencia en vigencia (422).</li>
 *   <li>Se calcula el deducible con las condiciones vigentes. Si cambiaron respecto a la vista previa
 *       (versión o valor neto informado), se rechaza con 409 para que el asesor informe el valor nuevo.</li>
 *   <li>Se asigna el número R-AAAA-NNNNNN con la secuencia de la base de datos y se guarda.</li>
 * </ol>
 */
public class RegisterClaimUseCase {

    private final PolicyRepository policyRepository;
    private final ClaimRepository claimRepository;
    private final DeductibleCalculator deductibleCalculator;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public RegisterClaimUseCase(PolicyRepository policyRepository, ClaimRepository claimRepository,
                                DeductibleCalculator deductibleCalculator, UnitOfWork unitOfWork, Clock clock) {
        this.policyRepository = policyRepository;
        this.claimRepository = claimRepository;
        this.deductibleCalculator = deductibleCalculator;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    public ClaimRegistration execute(RegisterClaimCommand command) {
        OffsetDateTime now = BusinessTime.now(clock);
        OffsetDateTime occurredAt = BusinessTime.normalize(command.occurredAt());
        if (occurredAt.isAfter(now)) {
            throw new InvalidFieldException("fechaHoraOcurrencia", ClaimMessages.OCCURRENCE_IN_FUTURE);
        }
        if (command.simulate()) {
            return unitOfWork.inReadOnlyTransaction(() ->
                    process(command, occurredAt, now, policyRepository.findByNumber(command.policyNumber())));
        }
        return unitOfWork.inTransaction(() ->
                process(command, occurredAt, now, policyRepository.findByNumberForUpdate(command.policyNumber())));
    }

    private ClaimRegistration process(RegisterClaimCommand command, OffsetDateTime occurredAt, OffsetDateTime now,
                                      Optional<Policy> found) {
        Policy policy = found.orElseThrow(() -> new ResourceNotFoundException("No existe una póliza con el número indicado."));

        Optional<Claim> existing = findSameDamage(command, policy, occurredAt);
        if (existing.isPresent()) {
            return ClaimRegistration.alreadyRegistered(existing.get());
        }

        policy.ensureCovers(command.coverage(), occurredAt);
        DeductibleQuote quote = deductibleCalculator.quote(policy, command.coverage(), occurredAt, command.estimatedLoss());
        ensureMatchesPreview(command, quote);
        if (command.simulate()) {
            return ClaimRegistration.simulated(quote);
        }

        String number = ClaimNumber.format(now.getYear(), claimRepository.nextNumberSequence());
        Claim claim = Claim.register(number, policy.id(), command.coverage(), occurredAt, command.estimatedLoss(),
                command.description(), command.reporter(), quote, command.advisorId(), now);
        return ClaimRegistration.created(claimRepository.save(claim));
    }

    private Optional<Claim> findSameDamage(RegisterClaimCommand command, Policy policy, OffsetDateTime occurredAt) {
        if (command.reporter() == null) {
            return Optional.empty();
        }
        return claimRepository.findSameDamage(policy.id(), command.coverage(), occurredAt, command.reporter());
    }

    private static void ensureMatchesPreview(RegisterClaimCommand command, DeductibleQuote quote) {
        Integer expectedVersion = command.expectedConditionsVersion();
        if (expectedVersion != null && expectedVersion != quote.conditionsVersion()) {
            throw new ConflictException("Las condiciones de deducible cambiaron desde la vista previa. "
                    + "Vuelva a calcular e informe el nuevo valor al asegurado antes de registrar.");
        }
        if (command.informedNetValue() != null && !Objects.equals(command.informedNetValue(), quote.netValue())) {
            throw new ConflictException("El valor neto estimado cambió desde la vista previa. "
                    + "Vuelva a calcular e informe el nuevo valor al asegurado antes de registrar.");
        }
    }
}
