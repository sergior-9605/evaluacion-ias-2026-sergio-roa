package com.ias.evaluacion.infrastructure.persistence.entity;

import com.ias.evaluacion.domain.model.deductible.DeductibleMethod;
import com.ias.evaluacion.domain.model.policy.Coverage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Condición de deducible por amparo. La aplicación solo la lee; el área técnica la ajusta en la tabla. */
@Entity
@Table(name = "condicion_deducible")
@Getter
@NoArgsConstructor
public class DeductibleConditionEntity {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "amparo", length = 20)
    private Coverage coverage;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo", nullable = false, length = 40)
    private DeductibleMethod method;

    @Column(name = "porcentaje", nullable = false, precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(name = "minimo", nullable = false)
    private long minimum;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "actualizado_en", nullable = false)
    private OffsetDateTime updatedAt;
}
