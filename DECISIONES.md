# Decisiones técnicas – <Nombre del reto>

> Documento obligatorio de la prueba. Llénalo mientras desarrollas, no al final.

## 1. Contexto y entendimiento del problema
- Qué entendí que se pide (2–3 líneas).
- **Alcance incluido:** …
- **Fuera de alcance (y por qué):** …

## 2. Supuestos
| # | Supuesto | Impacto si es falso |
|---|---|---|
| S1 | … | … |

## 3. Decisiones de diseño (formato ADR corto)

### D1 – Estilo arquitectónico: hexagonal en monolito modular
- **Decisión:** Puertos y adaptadores en un solo módulo, paquetes `domain / application / infrastructure`.
- **Por qué:** aísla reglas de negocio de frameworks; dominio testeable sin Spring; permite cambiar persistencia (H2 → Postgres) sin tocar casos de uso.
- **Alternativas descartadas:**
  - *Capas clásicas controller/service/repository*: más rápido, pero acopla el negocio a JPA/Spring.
  - *Microservicios*: el alcance no lo justifica; agrega red, consistencia eventual y operación.
  - *Multi-módulo Gradle (scaffold limpio)*: fuerza la regla de dependencias en compilación, pero es costoso para 2 h. Lo usaría en producción.
- **Consecuencias:** más clases (mappers, puertos); mitigado con convenciones de nombres.

### D2 – Stack: Spring Boot MVC (imperativo) vs WebFlux
- **Decisión / Por qué / Descartadas / Consecuencias:** …

### D3 – Persistencia y modelo de datos
- Tablas, claves, constraints, **índices** y por qué.
- Transacciones: dónde va `@Transactional` y por qué.
- Concurrencia: `@Version` (optimistic locking) → 409. Descartado pessimistic locking porque …

### D4 – Contrato de API
| Método | Ruta | Respuestas | Notas |
|---|---|---|---|
| POST | /api/v1/… | 201, 400, 409 | … |

- Errores en formato RFC 7807 (`ProblemDetail`).

### D5 – Manejo de estados / reglas de negocio
- Transiciones permitidas, dónde viven (entidad), cómo se rechazan.

### D6 – Prevención de XSS en los endpoints
- **Decisión:** defensa en capas.
  1. **Validación de entrada** con la anotación propia `@SafeText` en todo campo de texto de los DTOs y en los parámetros de consulta y ruta. Rechaza `<`, `>`, `javascript:`, `on*=`, `data:text/html`, entidades y `%3c/%3e`. Normaliza Unicode (NFKC) antes de evaluar. Respuesta: **400**.
  2. **Las respuestas de error no reflejan el valor recibido**: solo el campo y la regla incumplida (evita XSS reflejado).
  3. **Cabeceras HTTP** (`SecurityConfig`): `Content-Security-Policy: default-src 'none'`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`. Las respuestas son siempre JSON, así que el navegador no las interpreta como HTML.
- **Por qué rechazar y no "limpiar":** escapar la entrada (p. ej. `StringEscapeUtils.escapeHtml4` sobre cada DTO) cambia los datos sin avisar. Además guarda en la base texto ya escapado, que luego se escapa dos veces, y el escape correcto depende de dónde se muestre (HTML, atributo, JS, URL), cosa que el backend no sabe. Un 400 es explícito y deja la base de datos limpia.
- **Alternativas descartadas:**
  - *Sanitizar con OWASP Java HTML Sanitizer*: tiene sentido cuando el negocio **requiere** HTML enriquecido; no es el caso.
  - *Filtro global que revise todo el cuerpo*: se acopla al formato del JSON y da falsos positivos en campos que no son texto libre.
- **Consecuencias:** un texto legítimo con `<` (p. ej. "precio < 100") se rechaza. Es aceptable para este dominio; si se necesitara, se usaría un validador por campo con una lista permitida.
- **Responsabilidad del front:** codificar la salida según el contexto (Angular ya lo hace por defecto con la interpolación).

### D7 – Seguridad de la API sin autenticación
- El reto no exige login. La API no guarda estado (no hay sesión ni cookies), por eso CSRF está desactivado.
- En producción: OAuth2 Resource Server con JWT emitido por un proveedor de identidad (p. ej. AWS Cognito o Azure AD) y autorización por rol en el caso de uso.

## 4. Seguridad
| Amenaza | Control aplicado | Pendiente en producción |
|---|---|---|
| Entrada maliciosa / inválida | Bean Validation en DTOs | — |
| Fuga de información en errores | Handler global sin stacktrace | — |
| SQL Injection | JPA con parámetros | — |
| Enumeración de recursos (IDOR) | UUID | AuthZ por propietario |
| Secretos | Variables de entorno | Vault / Secrets Manager |
| Autenticación | (no requerida en el reto) | OAuth2 Resource Server + JWT |
| Dependencias vulnerables | — | OWASP dependency-check en pipeline |

## 5. Estrategia de pruebas
- **Unitarias de dominio:** qué reglas cubren.
- **Unitarias de casos de uso:** mocks/fakes de puertos.
- **Integración:** endpoints con MockMvc (happy path + errores).
- **Cobertura:** X % (JaCoCo). **No cubierto y por qué:** …
- **Siguiente test que agregaría:** Testcontainers con Postgres real / test de concurrencia.

### Criterios de aceptación
- [ ] Dado … cuando … entonces …

## 6. Riesgos técnicos
| Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|
| Actualizaciones concurrentes | Media | Alto | Optimistic locking |
| H2 difiere de la BD real | Media | Medio | Testcontainers en CI |
| Crecimiento de volumen | … | … | Paginación + índices |

## 7. Uso de IA
- Para qué la usé (ej. boilerplate, generar casos de prueba).
- Qué revisé/corregí manualmente y qué decisiones fueron mías.

## 8. Qué haría con más tiempo (backlog priorizado)
1. …
2. …

## 9. Cómo ejecutar
```bash
./gradlew test
./gradlew bootRun
# Swagger: http://localhost:8080/swagger-ui.html
```
