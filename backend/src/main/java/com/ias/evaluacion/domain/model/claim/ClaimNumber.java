package com.ias.evaluacion.domain.model.claim;

/** Número visible de la reclamación: R-AAAA-NNNNNN, con el consecutivo que entrega la secuencia de la base de datos. */
public final class ClaimNumber {

    private ClaimNumber() {
    }

    public static String format(int year, long sequence) {
        if (sequence <= 0) {
            throw new IllegalArgumentException("El consecutivo debe ser positivo");
        }
        return "R-%d-%06d".formatted(year, sequence);
    }
}
