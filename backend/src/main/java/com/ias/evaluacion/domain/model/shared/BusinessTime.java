package com.ias.evaluacion.domain.model.shared;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Hora del negocio: Colombia (UTC-5, sin horario de verano). */
public final class BusinessTime {

    public static final ZoneId ZONE = ZoneId.of("America/Bogota");

    private BusinessTime() {
    }

    /**
     * Lleva una fecha a hora de Colombia con precisión de minuto, que es la precisión con la que se reporta un daño.
     * Así dos llamadas por el mismo daño producen exactamente la misma ocurrencia (detección de duplicados).
     */
    public static OffsetDateTime normalize(OffsetDateTime value) {
        return value.atZoneSameInstant(ZONE).truncatedTo(ChronoUnit.MINUTES).toOffsetDateTime();
    }

    public static OffsetDateTime toBusinessZone(OffsetDateTime value) {
        return value == null ? null : value.atZoneSameInstant(ZONE).toOffsetDateTime();
    }

    public static OffsetDateTime now(Clock clock) {
        return OffsetDateTime.now(clock.withZone(ZONE));
    }
}
