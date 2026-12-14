package com.ias.evaluacion.domain.model.deductible;

import com.ias.evaluacion.domain.port.ClaimRepository;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * TERREMOTO: el deducible es un porcentaje del valor asegurado y se cobra una sola vez por evento sísmico.
 * <ul>
 *   <li>Evento: los movimientos dentro de las 72 h siguientes al primero son un solo evento; a las 72 h exactas
 *       o después empieza uno nuevo.</li>
 *   <li>El deducible del evento se consume en orden de registro:
 *       aplicado = min(pérdida, deducibleEvento − yaAplicadoEnEvento). Las reclamaciones ya registradas
 *       no se recalculan.</li>
 * </ul>
 * Requiere que el llamador tenga bloqueada la póliza para que dos registros simultáneos no consuman dos veces el saldo.
 */
public final class SeismicEventDeductibleStrategy implements DeductibleStrategy {

    public static final Duration EVENT_WINDOW = Duration.ofHours(72);

    private final ClaimRepository claimRepository;

    public SeismicEventDeductibleStrategy(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    @Override
    public DeductibleMethod method() {
        return DeductibleMethod.PORCENTAJE_VALOR_ASEGURADO_POR_EVENTO;
    }

    @Override
    public DeductibleQuote quote(DeductibleRequest request) {
        OffsetDateTime occurredAt = request.occurredAt();
        List<SeismicEventTotal> nearbyEvents = claimRepository.findSeismicEventTotals(
                request.policy().id(), occurredAt.minus(EVENT_WINDOW), occurredAt.plus(EVENT_WINDOW));
        SeismicEventTotal event = locateEvent(nearbyEvents, occurredAt)
                .orElse(new SeismicEventTotal(occurredAt, 0));

        DeductibleCondition condition = request.condition();
        long eventDeductible = condition.percentageWithMinimum(request.policy().insuredValue());
        long remaining = eventDeductible - event.appliedDeductible();
        return DeductibleQuote.of(request.estimatedLoss(), remaining, event.start(), condition.version());
    }

    /**
     * Evento al que pertenece la ocurrencia: el que empezó antes y sigue abierto (menos de 72 h).
     * Si se reporta tarde un movimiento anterior al inicio de un evento ya registrado y a menos de 72 h de él,
     * se une a ese evento para no cobrar el deducible dos veces (supuesto documentado).
     */
    static Optional<SeismicEventTotal> locateEvent(List<SeismicEventTotal> events, OffsetDateTime occurredAt) {
        Optional<SeismicEventTotal> open = events.stream()
                .filter(e -> !e.start().isAfter(occurredAt) && occurredAt.isBefore(e.start().plus(EVENT_WINDOW)))
                .max(Comparator.comparing(SeismicEventTotal::start));
        if (open.isPresent()) {
            return open;
        }
        return events.stream()
                .filter(e -> e.start().isAfter(occurredAt) && e.start().isBefore(occurredAt.plus(EVENT_WINDOW)))
                .min(Comparator.comparing(SeismicEventTotal::start));
    }
}
