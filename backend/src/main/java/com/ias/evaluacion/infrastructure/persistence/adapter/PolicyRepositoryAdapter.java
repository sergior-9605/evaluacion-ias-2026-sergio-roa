package com.ias.evaluacion.infrastructure.persistence.adapter;

import com.ias.evaluacion.domain.model.policy.Policy;
import com.ias.evaluacion.domain.port.PolicyRepository;
import com.ias.evaluacion.infrastructure.persistence.repository.PolicyJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PolicyRepositoryAdapter implements PolicyRepository {

    private final PolicyJpaRepository jpaRepository;

    @Override
    public Optional<Policy> findByNumber(String number) {
        return jpaRepository.findByNumber(number).map(PersistenceMapper::toDomain);
    }

    @Override
    public Optional<Policy> findByNumberForUpdate(String number) {
        return jpaRepository.findByNumberForUpdate(number).map(PersistenceMapper::toDomain);
    }
}
