package com.ias.evaluacion.infrastructure.persistence.repository;

import com.ias.evaluacion.infrastructure.persistence.entity.PolicyEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PolicyJpaRepository extends JpaRepository<PolicyEntity, UUID> {

    Optional<PolicyEntity> findByNumber(String number);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PolicyEntity p where p.number = :number")
    Optional<PolicyEntity> findByNumberForUpdate(@Param("number") String number);
}
