package com.ias.evaluacion.infrastructure.persistence.entity;

import com.ias.evaluacion.domain.model.policy.Coverage;
import com.ias.evaluacion.domain.model.policy.PolicyType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/** Fila de la tabla poliza. El esquema lo define Flyway (db/migration). Este corte no modifica pólizas. */
@Entity
@Table(name = "poliza")
@Getter
@NoArgsConstructor
public class PolicyEntity {

    @Id
    private UUID id;

    @Column(name = "numero", nullable = false, unique = true, length = 20)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private PolicyType type;

    @Column(name = "inmueble", nullable = false, length = 150)
    private String property;

    @Column(name = "ciudad", nullable = false, length = 80)
    private String city;

    @Column(name = "valor_asegurado", nullable = false)
    private long insuredValue;

    /** Amparos en una sola columna: la póliza se lee en una consulta, sin tabla hija. */
    @Convert(converter = CoverageSetConverter.class)
    @Column(name = "amparos", nullable = false, length = 100)
    private Set<Coverage> coverages;

    @Column(name = "inicio_vigencia", nullable = false)
    private LocalDate coverageStart;

    @Column(name = "fin_vigencia", nullable = false)
    private LocalDate coverageEnd;
}
