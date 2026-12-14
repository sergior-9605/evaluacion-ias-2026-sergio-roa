-- Carga inicial de §4.1 del enunciado y condiciones vigentes del área técnica.

INSERT INTO condicion_deducible (amparo, metodo, porcentaje, minimo, version, actualizado_en) VALUES
    ('INCENDIO',   'PORCENTAJE_PERDIDA',                    10.00, 1000000, 1, TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00-05:00'),
    ('DANOS_AGUA', 'PORCENTAJE_PERDIDA',                    10.00, 1000000, 1, TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00-05:00'),
    ('HURTO',      'PORCENTAJE_PERDIDA',                    15.00, 1000000, 1, TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00-05:00'),
    ('TERREMOTO',  'PORCENTAJE_VALOR_ASEGURADO_POR_EVENTO',  2.00,       0, 1, TIMESTAMP WITH TIME ZONE '2026-01-01 00:00:00-05:00');

INSERT INTO poliza (id, numero, tipo, inmueble, ciudad, valor_asegurado, amparos, inicio_vigencia, fin_vigencia) VALUES
    ('00000000-0000-0000-0000-000000000315', 'HOG-2026-00315', 'INDIVIDUAL',  'Apartamento', 'Bucaramanga',
     380000000, 'INCENDIO,TERREMOTO,DANOS_AGUA', DATE '2026-03-01', DATE '2027-02-28'),
    ('00000000-0000-0000-0000-000000001877', 'HOG-2025-01877', 'INDIVIDUAL',  'Casa', 'Piedecuesta',
     520000000, 'INCENDIO,TERREMOTO,DANOS_AGUA,HURTO', DATE '2025-12-15', DATE '2026-12-14'),
    ('00000000-0000-0000-0000-000000000902', 'HOG-2026-00902', 'INDIVIDUAL',  'Apartamento', 'Floridablanca',
     245000000, 'INCENDIO,DANOS_AGUA,HURTO', DATE '2026-05-10', DATE '2027-05-09'),
    ('00000000-0000-0000-0000-000000100011', 'COP-2024-00011', 'COPROPIEDAD', 'Conjunto Torres del Parque (412 unidades)', 'Bucaramanga',
     68000000000, 'INCENDIO,TERREMOTO,DANOS_AGUA', DATE '2026-01-01', DATE '2026-12-31'),
    ('00000000-0000-0000-0000-000000100004', 'COP-2025-00004', 'COPROPIEDAD', 'Edificio Mirador de Cabecera (186 unidades)', 'Bucaramanga',
     31500000000, 'INCENDIO,TERREMOTO,DANOS_AGUA', DATE '2026-04-01', DATE '2027-03-31');

-- R-2026-000871: DANOS_AGUA 2.400.000 → 10 % = 240.000, se aplica el mínimo de 1.000.000; neto 1.400.000.
INSERT INTO reclamacion (id, numero, poliza_id, amparo, fecha_hora_ocurrencia, valor_estimado_perdida,
                         deducible_aplicado, valor_neto_estimado, descripcion, estado, evento_sismico_inicio,
                         version_condiciones, reportante_tipo_documento, reportante_numero_documento,
                         reportante_nombre, reportante_telefono, asesor_id, registrada_en) VALUES
    ('00000000-0000-0000-0000-000000000871', 'R-2026-000871', '00000000-0000-0000-0000-000000001877', 'DANOS_AGUA',
     TIMESTAMP WITH TIME ZONE '2026-07-02 06:40:00-05:00', 2400000, 1000000, 1400000,
     'Reclamación histórica (carga inicial).', 'CERRADA', NULL, 1, 'CC', '63541287',
     'Marta Lucía Pinzón Ardila', '3157782140', 'carga-inicial', TIMESTAMP WITH TIME ZONE '2026-07-02 08:00:00-05:00');
