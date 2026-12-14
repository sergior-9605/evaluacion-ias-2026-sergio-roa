# Evaluación técnica IAS 2026 — Sergio Roa

> Reto: ver [docs/ENUNCIADO.md](docs/ENUNCIADO.md) · Decisiones: [DECISIONES.md](DECISIONES.md) · Historias: [docs/historias/BACKLOG.md](docs/historias/BACKLOG.md)

## Descripción
<2–3 líneas de qué resuelve la solución.>

## Stack
Java 21 · Spring Boot 3.5 (MVC) · Spring Data JPA · H2 en memoria · Bean Validation · Spring Security (cabeceras) · springdoc-openapi · JUnit 5 · Mockito · AssertJ · JaCoCo

## Arquitectura
Arquitectura hexagonal (puertos y adaptadores) en un monolito modular. Las dependencias siempre apuntan hacia el dominio.

```mermaid
flowchart LR
    Cliente -->|HTTP JSON| REST[entrypoint/rest<br/>Controllers + DTOs]
    REST --> UC[application/usecase]
    UC --> DOM[domain/model<br/>reglas de negocio]
    UC --> PORT[[domain/port]]
    PERS[infrastructure/persistence<br/>JPA adapters] -. implementa .-> PORT
    PERS --> DB[(H2)]
```

| Paquete | Responsabilidad |
|---|---|
| `domain` | Modelo, reglas y puertos. Java puro, sin framework. |
| `application` | Casos de uso: orquestan el dominio a través de los puertos. |
| `infrastructure` | REST, persistencia, configuración y seguridad. |

## Cómo ejecutar
```bash
./gradlew bootRun
```
- Swagger UI: http://localhost:8080/swagger-ui.html
- Salud: http://localhost:8080/actuator/health

## Cómo probar
```bash
./gradlew test
```
Reporte de cobertura: `build/reports/jacoco/test/html/index.html`

## Endpoints
| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| | | | |

Ejemplo:
```bash
curl -X POST http://localhost:8080/api/v1/... -H "Content-Type: application/json" -d '{...}'
```

## Seguridad
- Protección XSS en tres capas: validación `@SafeText`, errores que no reflejan la entrada y cabeceras CSP/nosniff. Ver DECISIONES.md › D6.
- Errores en formato RFC 7807, sin stacktrace.
- Sin secretos en el código: la BD se configura con `DB_URL`, `DB_USER` y `DB_PASSWORD`.

## Trazabilidad
Cada commit referencia su historia de usuario: `feat(HU-01): ...`, `test(HU-01): ...`, `docs: ...`.

## Siguientes pasos
1. …
