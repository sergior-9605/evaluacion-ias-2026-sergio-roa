package com.ias.evaluacion.domain.port;

import com.ias.evaluacion.domain.model.policy.Policy;

import java.util.Optional;

public interface PolicyRepository {

    Optional<Policy> findByNumber(String number);

    /** Busca la póliza y la bloquea (SELECT ... FOR UPDATE) hasta el fin de la transacción en curso. */
    Optional<Policy> findByNumberForUpdate(String number);
}
