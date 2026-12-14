-- Esquema del corte de reclamaciones. SQL compatible con PostgreSQL y con H2 en modo PostgreSQL (pruebas).

CREATE TABLE poliza (
    id               UUID         PRIMARY KEY,
    numero           VARCHAR(20)  NOT NULL,
    tipo             VARCHAR(20)  NOT NULL,
    inmueble         VARCHAR(150) NOT NULL,
    ciudad           VARCHAR(80)  NOT NULL,
    valor_asegurado  BIGINT       NOT NULL,
    amparos          VARCHAR(100) NOT NULL,
    inicio_vigencia  DATE         NOT NULL,
    fin_vigencia     DATE         NOT NULL,
    CONSTRAINT uq_poliza_numero UNIQUE (numero),
    CONSTRAINT ck_poliza_vigencia CHECK (fin_vigencia >= inicio_vigencia)
);

-- Condiciones de deducible: el área técnica las ajusta aquí (con version = version + 1) sin desplegar.
CREATE TABLE condicion_deducible (
    amparo          VARCHAR(20)              PRIMARY KEY,
    metodo          VARCHAR(40)              NOT NULL,
    porcentaje      NUMERIC(5, 2)            NOT NULL,
    minimo          BIGINT                   NOT NULL,
    version         INTEGER                  NOT NULL,
    actualizado_en  TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_condicion_porcentaje CHECK (porcentaje >= 0 AND porcentaje <= 100),
    CONSTRAINT ck_condicion_minimo CHECK (minimo >= 0)
);

-- Consecutivo del número R-AAAA-NNNNNN. Arranca después de la última reclamación existente (R-2026-000871).
CREATE SEQUENCE seq_numero_reclamacion START WITH 872 INCREMENT BY 1;

CREATE TABLE reclamacion (
    id                          UUID                     PRIMARY KEY,
    numero                      VARCHAR(20)              NOT NULL,
    poliza_id                   UUID                     NOT NULL,
    amparo                      VARCHAR(20)              NOT NULL,
    fecha_hora_ocurrencia       TIMESTAMP WITH TIME ZONE NOT NULL,
    valor_estimado_perdida      BIGINT                   NOT NULL,
    deducible_aplicado          BIGINT                   NOT NULL,
    valor_neto_estimado         BIGINT                   NOT NULL,
    descripcion                 VARCHAR(500)             NOT NULL,
    estado                      VARCHAR(20)              NOT NULL,
    evento_sismico_inicio       TIMESTAMP WITH TIME ZONE,
    version_condiciones         INTEGER                  NOT NULL,
    reportante_tipo_documento   VARCHAR(5)               NOT NULL,
    reportante_numero_documento VARCHAR(15)              NOT NULL,
    reportante_nombre           VARCHAR(120)             NOT NULL,
    reportante_telefono         VARCHAR(10)              NOT NULL,
    asesor_id                   VARCHAR(50)              NOT NULL,
    registrada_en               TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_reclamacion_poliza FOREIGN KEY (poliza_id) REFERENCES poliza (id),
    CONSTRAINT uq_reclamacion_numero UNIQUE (numero),
    -- "Vuelve a llamar por el mismo daño": misma póliza, amparo, ocurrencia y reportante.
    CONSTRAINT uq_reclamacion_mismo_dano UNIQUE (poliza_id, amparo, fecha_hora_ocurrencia,
                                                 reportante_tipo_documento, reportante_numero_documento),
    CONSTRAINT ck_reclamacion_valores CHECK (valor_estimado_perdida > 0 AND deducible_aplicado >= 0
                                             AND valor_neto_estimado >= 0)
);

-- Consulta paginada de reclamaciones recientes de una póliza (ORDER BY ocurrencia DESC LIMIT n).
CREATE INDEX idx_reclamacion_poliza_ocurrencia ON reclamacion (poliza_id, fecha_hora_ocurrencia DESC);

-- Suma del deducible ya consumido por evento sísmico de una póliza.
CREATE INDEX idx_reclamacion_poliza_evento ON reclamacion (poliza_id, evento_sismico_inicio);
