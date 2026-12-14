package com.ias.evaluacion.domain.port;

import java.util.function.Supplier;

/** Límite transaccional, para que los casos de uso no dependan de Spring. */
public interface UnitOfWork {

    <T> T inTransaction(Supplier<T> work);

    <T> T inReadOnlyTransaction(Supplier<T> work);
}
