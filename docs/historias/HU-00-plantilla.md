# HU-XX — <Título corto>

**Como** <rol>
**quiero** <acción>
**para** <beneficio de negocio>

## Criterios de aceptación
- [ ] **CA1** – Dado <contexto>, cuando <acción>, entonces <resultado verificable> (HTTP xxx).
- [ ] **CA2** – Dado …, cuando <dato inválido>, entonces 400 con el campo en error.
- [ ] **CA3** – Dado …, cuando <regla de negocio violada>, entonces 422.
- [ ] **CA4** – Dado un texto con HTML/script, cuando se envía, entonces 400 y no se refleja.

## Diseño
- Endpoint: `METHOD /api/v1/...`
- Caso de uso: `XxxUseCase`
- Reglas de dominio: …
- Datos: tabla/columnas nuevas, índices, constraints.

## Pruebas
- Unitarias: …
- Integración: …

## Notas / supuestos
- …
