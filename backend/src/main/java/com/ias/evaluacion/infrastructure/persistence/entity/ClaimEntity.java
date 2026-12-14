package com.ias.evaluacion.infrastructure.persistence.entity;

import com.ias.evaluacion.domain.model.claim.ClaimStatus;
import com.ias.evaluacion.domain.model.policy.Coverage;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Fila de la tabla reclamacion. Referencia la póliza por id (sin asociación JPA) para que listar
 * reclamaciones nunca dispare consultas adicionales. Constraints e índices: ver V1__esquema.sql.
 */
@Entity
@Table(name = "reclamacion")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ClaimEntity {

    @Id
    private UUID id;

    @Column(name = "numero", nullable = false, unique = true, length = 20)
    private String number;

    @Column(name = "poliza_id", nullable = false)
    private UUID policyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "amparo", nullable = false, length = 20)
    private Coverage coverage;

    @Column(name = "fecha_hora_ocurrencia", nullable = false)
    private OffsetDateTime occurredAt;

    @Column(name = "valor_estimado_perdida", nullable = false)
    private long estimatedLoss;

    @Column(name = "deducible_aplicado", nullable = false)
    private long deductible;

    @Column(name = "valor_neto_estimado", nullable = false)
    private long netValue;

    @Column(name = "descripcion", nullable = false, length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private ClaimStatus status;

    @Column(name = "evento_sismico_inicio")
    private OffsetDateTime seismicEventStart;

    @Column(name = "version_condiciones", nullable = false)
    private int conditionsVersion;

    @Embedded
    private ReporterEmbeddable reporter;

    @Column(name = "asesor_id", nullable = false, length = 50)
    private String advisorId;

    @Column(name = "registrada_en", nullable = false)
    private OffsetDateTime registeredAt;

    @Override
    public String toString() {
        return "ClaimEntity[" + number + "]";
    }
}
