package com.ias.evaluacion.infrastructure.persistence.entity;

import com.ias.evaluacion.domain.model.claim.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Reportante embebido en la reclamación (no es una entidad propia). */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ReporterEmbeddable {

    @Enumerated(EnumType.STRING)
    @Column(name = "reportante_tipo_documento", nullable = false, length = 5)
    private DocumentType documentType;

    @Column(name = "reportante_numero_documento", nullable = false, length = 15)
    private String documentNumber;

    @Column(name = "reportante_nombre", nullable = false, length = 120)
    private String name;

    @Column(name = "reportante_telefono", nullable = false, length = 10)
    private String phone;

    @Override
    public String toString() {
        return "ReporterEmbeddable[" + documentType + "]";
    }
}
