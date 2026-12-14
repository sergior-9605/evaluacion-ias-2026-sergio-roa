# Morada Segura — registro de reclamaciones (evaluación técnica IAS 2026)

> Reto: [docs/ENUNCIADO.md](docs/ENUNCIADO.md) · Decisiones: [DECISIONES.md](DECISIONES.md)

## Descripción
Corte vertical del registro de reclamaciones de hogar: registra la reclamación durante la llamada (cobertura,
deducible por amparo con evento sísmico de 72 h, duplicados idempotentes, número `R-AAAA-NNNNNN`) y consulta el
resumen de la póliza con sus reclamaciones recientes paginadas y con los datos personales enmascarados.

## Stack
Java 21 · Spring Boot 3.5 (MVC) · Spring Data JPA · PostgreSQL 16 (docker-compose) · Flyway · Bean Validation ·
Spring Security (cabeceras) · springdoc-openapi · JUnit 5 · AssertJ · H2 en modo PostgreSQL (solo pruebas) · JaCoCo

## Arquitectura
Hexagonal (puertos y adaptadores) en un solo módulo: `backend/src/main/java/com/ias/evaluacion`.

| Paquete | Responsabilidad |
|---|---|
| `domain` | Modelo (Policy, Claim, Reporter), reglas de cobertura y deducible (Strategy), puertos. Java puro. |
| `application/usecase` | `RegisterClaimUseCase`, `GetPolicyClaimsUseCase`. |
| `infrastructure` | REST, JPA + Flyway, comando de volumen, configuración y seguridad. |

## Requisitos
- JDK 21
- Docker (para PostgreSQL). Las pruebas no lo necesitan.

## Cómo ejecutar
```bash
docker compose up -d                     # PostgreSQL en localhost:5433 (DB_PORT para cambiarlo)
cd backend
./gradlew bootRun                        # migra el esquema y carga los datos de §4.1
```
- Swagger UI: http://localhost:8080/swagger-ui.html
- Salud: http://localhost:8080/actuator/health
- Variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_POOL_SIZE` (los valores por defecto apuntan al Postgres local de docker-compose).

### Comando de volumen (para medir rendimiento)
```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=seed-volumen'
```
Completa 61.400 pólizas individuales (≈18.400 reclamaciones) y 38 copropiedades (900–11.400 reclamaciones;
COP-2024-00011 = 11.380 y COP-2025-00004 = 7.012). Inserta por lotes de 1.000; tarda alrededor de 1 minuto y no
se repite si el volumen ya está cargado. Para empezar de cero: `docker compose down -v`.

## Cómo probar
```bash
cd backend
./gradlew test
```
Cobertura: `backend/build/reports/jacoco/test/html/index.html`.

## Endpoints
| Método | Ruta | Respuestas |
|---|---|---|
| POST | `/polizas/{numeroPoliza}/reclamaciones` | 201 creada · 200 mismo daño ya registrado · 400 · 404 · 409 · 422 |
| POST | `/polizas/{numeroPoliza}/reclamaciones?simular=true` | 200 vista previa de deducible y neto (no guarda) |
| GET | `/polizas/{numeroPoliza}/reclamaciones?page=0&size=20` | 200 (size ≤ 50) · 400 · 404 |

Todas las peticiones POST llevan la cabecera `X-Asesor-Id` (asesor simulado).

```bash
curl -X POST http://localhost:8080/polizas/HOG-2026-00315/reclamaciones \
  -H "Content-Type: application/json" -H "X-Asesor-Id: asesor-001" \
  -d '{"amparo":"TERREMOTO","fechaHoraOcurrencia":"2026-11-14T03:12:00-05:00","valorEstimadoPerdida":6800000,
       "descripcion":"Grietas en muros","reportante":{"tipoDocumento":"CC","numeroDocumento":"1098765432",
       "nombre":"Ana Gómez","telefono":"3001234567"}}'
```

Campos opcionales ampliados en el POST: `versionCondiciones` y `valorNetoInformado` (lo que el asesor vio en la
vista previa). Si al guardar ya no coinciden con lo vigente → 409, para que el asesor informe el valor nuevo.

## Ajustar condiciones de deducible (sin desplegar)
```sql
UPDATE condicion_deducible SET porcentaje = 12.00, version = version + 1, actualizado_en = now()
WHERE amparo = 'DANOS_AGUA';
```

## Seguridad y datos personales
- Documento y teléfono del reportante salen enmascarados desde el servidor (`******1287`); respuestas con `Cache-Control: no-store`.
- XSS: `@SafeText` en todo texto de entrada, errores que no reflejan la entrada y cabeceras CSP/nosniff/X-Frame-Options.
- Errores en ProblemDetail (RFC 7807), sin stacktrace.
