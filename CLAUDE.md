# CLAUDE.md — Reglas del proyecto

Proyecto para la evaluación técnica IAS 2026. Responde siempre en **español**.
El enunciado del reto está en `docs/ENUNCIADO.md`. Las historias de usuario en `docs/historias/`.
El documento de decisiones (obligatorio, se evalúa) es `DECISIONES.md`.

## Forma de trabajo (obligatoria)

1. **Nunca escribas código sin una historia de usuario aprobada.** Si te piden "implementa X" y no hay
   HU en `docs/historias/`, propón primero la HU y espera aprobación.
2. Trabaja **una HU a la vez**, en este orden: dominio + tests → caso de uso + tests → adaptadores
   (REST/persistencia) + test de integración → actualizar docs.
3. Al terminar una HU:
   - `./gradlew test` debe pasar. Si falla, arréglalo antes de seguir; no desactives tests.
   - Marca los criterios de aceptación cumplidos en el archivo de la HU y su estado en `docs/historias/BACKLOG.md`.
   - Agrega a `DECISIONES.md` cada decisión tomada (qué, por qué, alternativa descartada).
   - Propón el mensaje de commit (Conventional Commits con la HU): `feat(HU-01): crear pedido`.
     **No hagas commit ni push sin que te lo pida.**
4. Si algo del enunciado es ambiguo: **no inventes**. Propón un supuesto y anótalo en DECISIONES.md › Supuestos.
5. Antes de cambiar algo fuera de la HU actual, pregunta.

## Reto actual: reclamaciones Morada Segura (full-stack) — LEER PRIMERO

Enunciado en `docs/ENUNCIADO.md`. Estructura del repo: `backend/` (Spring Boot, lo de abajo) y `frontend/` (Angular).
Archivos obligatorios en la raíz: README.md, DECISIONES.md (con el formato EXACTO del enunciado §8, horas de
inicio / fin Parte 1 / fin), INCIDENTE.md, RIESGOS.md, GUIA-EXTENSION.md. Solo 2 endpoints y 2 entidades
(Poliza, Reclamacion; el reportante es @Embeddable). Prioridad si falta tiempo: Parte 1 > Parte 2 > Parte 3.
Rutas del contrato: `/polizas/{numeroPoliza}/reclamaciones` (sin `/api/v1`, respeta el contrato).

Reglas de negocio (validar con los datos de §4.1 en tests):
- Hora de negocio `America/Bogota`. Inyectar `Clock` (tests con 2026-11-19T10:00-05:00). Ocurrencia > ahora → 400.
- Cobertura: amparo contratado y ocurrencia entre inicio 00:00 y fin 23:59:59 → si no, 422 con motivo. Póliza inexistente → 404.
- Deducible: INCENDIO/DANOS_AGUA 10 % pérdida, mín 1.000.000; HURTO 15 %, mín 1.000.000;
  TERREMOTO 2 % del valor asegurado, una vez por evento sísmico. Las condiciones van en una TABLA de
  configuración (no en código) para cambiarlas sin desplegar. Cálculo con Strategy por amparo. `long`/`BigDecimal`, sin decimales.
- Evento sísmico por póliza: ventana de 72 h desde la primera ocurrencia del evento. Deducible del evento se
  consume en orden de registro: aplicado = min(pérdida, deducibleEvento − yaAplicadoEnEvento). Nunca se recalculan
  reclamaciones ya registradas (el valor informado no puede cambiar). Guardar en la reclamación `eventoSismicoInicio`.
  Neto = max(0, pérdida − deducible).
  Esperado: #1 00315 6.8M → ded 6.800.000 neto 0 · #2 00315 4.5M (misma ventana) → ded 800.000 neto 3.700.000 ·
  #5 00315 2026-11-17 08:05 (>72 h) → evento nuevo, ded 2.000.000 neto 0 · #3 00902 TERREMOTO → 422 no contratado ·
  #4 01877 DANOS_AGUA 3.2M → ded 1.000.000 neto 2.200.000.
- Concurrencia: registro de la misma póliza serializado con `SELECT ... FOR UPDATE` (PESSIMISTIC_WRITE) sobre la póliza
  dentro de la transacción, para que dos llamadas simultáneas no consuman dos veces el deducible del evento.
- Duplicados ("vuelve a llamar por el mismo daño"): constraint único (poliza, amparo, fechaHoraOcurrencia,
  tipoDocumento, numeroDocumento) → devolver 200 con la reclamación existente (idempotente), no crear otra.
- Vista previa del deducible antes de guardar: POST con `?simular=true` (misma lógica, no persiste) que devuelve
  deducible y neto + `versionCondiciones`. Al guardar, si la versión cambió → 409 para que el asesor reinforme.
- Número `R-AAAA-NNNNNN` con secuencia de BD (no `max()+1`).
- GET: resumen de póliza + reclamaciones recientes PAGINADAS (`page`, `size` ≤ 50, orden ocurrencia desc) en
  UNA consulta (sin N+1); el deducible ya está persistido, no se recalcula. Índice (poliza_id, fecha_ocurrencia desc).
- Datos personales: documento y teléfono se devuelven ENMASCARADOS desde el servidor (`******1287`); nunca en logs;
  respuesta con `Cache-Control: no-store`. El frontend no usa localStorage/sessionStorage para datos del reportante.
- Validaciones: CC/CE 6–10 dígitos, NIT 9 dígitos + DV (`^\d{9}-?\d$`), PA 6–9 alfanuméricos, teléfono `^3\d{9}$`,
  descripción ≤ 500 + @SafeText. Mensajes idénticos en cliente y servidor (mismo texto, documentar dónde están).
- Asesor simulado: header `X-Asesor-Id` fijo; documentar integración real (OAuth2/JWT) en DECISIONES.
- Comando de volumen: perfil/arg `seed-volumen` que carga §4.1 y genera ~61.400 pólizas individuales
  (0,3 recl. promedio), 38 copropiedades (900–11.400; COP-2024-00011 = 11.380, COP-2025-00004 = 7.012) con
  inserts por lotes (JdbcTemplate batch). Postgres en docker-compose preferido; H2 aceptable si falta tiempo (documentar).
- Medición: script de rendimiento (p95 de GET COP-2024-00011 y POST) + revisión de accesibilidad automática (axe).

Frontend (Angular, `frontend/`): búsqueda de póliza, resumen, tabla paginada de reclamaciones (no cargar 11.380
filas, sin auto-refresco; si se refresca, solo con pestaña visible), formulario reactivo con vista previa de
deducible (debounce + cancelar petición anterior con switchMap), errores del servidor mapeados a cada campo,
WCAG 2.2 AA (labels, `aria-describedby` en errores, foco al primer error, contraste, navegación con teclado),
reintentos solo con backoff, timeout coherente. Tests de componente + axe.

## Arranque del proyecto (solo si todavía no existe `build.gradle`)

Cuando te pidan "crear la base del proyecto", genera exactamente esto, sin nada de dominio:

- **Gradle (Groovy) + Java 21 toolchain + Spring Boot 3.5.x**, `group = 'com.ias'`, paquete raíz `com.ias.evaluacion`.
  Dependencias: web, validation, data-jpa, security, actuator, `springdoc-openapi-starter-webmvc-ui`, lombok,
  H2 (runtime), starter-test, spring-security-test. Plugin `jacoco` con reporte HTML y XML después de `test`.
  Gradle wrapper incluido (`gradle wrapper`; si no hay Gradle instalado, copia el wrapper del proyecto
  indicado en `CLAUDE.local.md` — solo `gradlew`, `gradlew.bat` y `gradle/wrapper/`, nada de su código).
- **`application.yml`**: H2 en memoria con `${DB_URL}`, `${DB_USER}`, `${DB_PASSWORD}` y valores por defecto;
  `jpa.open-in-view: false`; `server.error.include-stacktrace/message/binding-errors: never`;
  actuator solo `health`; Swagger en `/swagger-ui.html`. **No** activar `spring.mvc.problemdetails.enabled`.
- **Aplicación**: `@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)`.
- **Excepciones de dominio** (`domain/exception`): `DomainException` (abstracta), `ResourceNotFoundException`,
  `BusinessRuleViolationException`, `ConflictException`.
- **`GlobalExceptionHandler`** en `infrastructure/entrypoint/rest`: **debe extender `ResponseEntityExceptionHandler`**
  (si no, el manejador por defecto de Spring responde primero a los errores de validación y los 404/405 terminan en 500).
  Sobrescribe `handleMethodArgumentNotValid` (400 con lista `errors` de `{field, message}`, **sin el valor recibido**),
  `handleHandlerMethodValidationException` y `handleHttpMessageNotReadable` (400). Mapea las excepciones de dominio
  a 404 / 422 / 409, `ObjectOptimisticLockingFailureException` y `DataIntegrityViolationException` a 409 y
  `Exception` a 500 genérico con log. Siempre `ProblemDetail`, nunca el stacktrace.
- **Anti-XSS** en `infrastructure/entrypoint/rest/validation`: anotación `@SafeText` + `SafeTextValidator`
  (null es válido). Normaliza con `Normalizer.Form.NFKC` y rechaza, sin distinguir mayúsculas, `<`, `>`,
  `javascript:`, `vbscript:`, `data:text/html`, `\bon[a-z]+\s*=`, `&#`, `%3c`, `%3e`.
- **`SecurityConfig`** (`infrastructure/config`): dos `SecurityFilterChain`.
  1. Swagger y api-docs: CSP más permisiva para que cargue la interfaz.
  2. API: sin estado, CSRF/httpBasic/formLogin desactivados, `permitAll`, cabeceras
     `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`, nosniff, `X-Frame-Options: DENY`,
     `Referrer-Policy: no-referrer`.
- **`UseCaseConfig`** vacío (`@Configuration`), donde se registran los casos de uso como `@Bean`.
- **Tests de la base**: test parametrizado de `SafeTextValidator` (textos válidos con tildes y signos; vectores
  XSS). Test de integración con un controlador **que viva solo en `src/test`**, que verifique: cabeceras de
  seguridad, XSS en el body y en un query param → 400 sin reflejar la entrada, JSON malformado → 400, y ruta
  inexistente → 404 en ProblemDetail.
- `./gradlew test` en verde antes de terminar. Mensaje de commit: `chore: estructura base hexagonal con protección XSS`.

## Arquitectura: hexagonal (puertos y adaptadores), monolito modular

```
com.ias.evaluacion
├── domain/            SIN Spring, SIN JPA, SIN Lombok @Entity. Java puro.
│   ├── model/         Entidades y value objects. Las reglas de negocio viven AQUÍ (modelo rico).
│   ├── exception/     DomainException, ResourceNotFoundException(404), BusinessRuleViolationException(422), ConflictException(409)
│   └── port/          Interfaces de salida (XxxRepository, XxxPublisher)
├── application/
│   └── usecase/       Un caso de uso por clase, método execute(...). Depende solo de domain.
└── infrastructure/
    ├── entrypoint/rest/   Controllers, DTOs request/response (records), mappers, GlobalExceptionHandler
    ├── persistence/       @Entity JPA (≠ modelo de dominio), Spring Data repos, adapters que implementan los puertos
    └── config/            Beans de casos de uso (@Bean), SecurityConfig
```

Reglas:
- Las dependencias apuntan hacia adentro: `infrastructure → application → domain`. Nunca al revés.
- Los casos de uso **no** llevan `@Service`: se registran como `@Bean` en `infrastructure/config/UseCaseConfig`.
- Entidad JPA y modelo de dominio son clases distintas; se mapean en el adapter.
- Estados del dominio: `enum` con transiciones permitidas validadas en la entidad
  (transición inválida → `BusinessRuleViolationException`).
- Varios "tipos" con comportamiento distinto → patrón Strategy + registro `Map<clave, estrategia>`, no `switch`.
- Value objects para datos con reglas (dinero, email, documento...): validan en el constructor.
- Dinero con `BigDecimal`, nunca `double`. Fechas con `java.time`.
- Identificadores expuestos: `UUID` (no secuenciales → evita enumeración/IDOR).

## API REST

- Prefijo `/api/v1`. Recursos en plural. Verbos y códigos correctos:
  POST → 201 + `Location`; GET → 200/404; PUT/PATCH → 200; DELETE → 204;
  validación → 400; regla de negocio → 422; duplicado o concurrencia → 409.
- Errores siempre en `ProblemDetail` (RFC 7807) vía `GlobalExceptionHandler`. Nunca stacktrace.
- Listados **paginados** (`page`, `size` con máximo 100). Nunca `findAll()` sin paginar.
- Documentar con anotaciones OpenAPI (`@Operation`, `@ApiResponse`). Swagger: `/swagger-ui.html`.
- Nunca exponer entidades JPA ni de dominio: siempre DTO de respuesta.

## Seguridad (obligatorio en cada endpoint)

- **XSS**: TODO campo `String` de un DTO de entrada lleva `@SafeText`, además de `@NotBlank`/`@Size(max=...)`.
  Los parámetros `@RequestParam`/`@PathVariable` de texto también llevan `@SafeText`
  (el controller lleva `@Validated`). Los `UUID` se reciben tipados como `UUID`.
- El handler de errores no refleja valores enviados por el usuario.
- Las cabeceras CSP / nosniff / X-Frame-Options ya están en `SecurityConfig`; no las quites.
- Sin secretos en código ni en `application.yml`: variables de entorno.
- Consultas solo con Spring Data / JPQL con parámetros. Nunca concatenar SQL.
- Límites de tamaño en todo (`@Size`, `@Max`) para evitar abuso.

## Datos y concurrencia

- Entidades que se actualizan llevan `@Version` (optimistic locking → 409).
- `@Transactional` en el adapter o caso de uso cuando haya más de una escritura.
- Constraints en BD (`unique`, `nullable=false`) e índices (`@Table(indexes=...)`) en campos de búsqueda.
- Operaciones de creación que puedan repetirse: evaluar idempotencia (constraint único).

## Pruebas

- Dominio: tests unitarios puros (sin Spring), casos borde y transiciones inválidas.
- Casos de uso: Mockito sobre los puertos.
- Por cada endpoint: test con `@SpringBootTest` + `MockMvc` (camino feliz + 400 + 404/409/422 + XSS rechazado).
- Nombres en español describiendo comportamiento: `debeRechazarCancelacionCuandoPedidoYaFueEnviado`.
- AssertJ para aserciones. `@DisplayName` en español.
- Cobertura con JaCoCo: `build/reports/jacoco/test/html/index.html`.

## Comandos

- Tests: `./gradlew test`
- Ejecutar: `./gradlew bootRun`
- Consola H2: no habilitada (a propósito).

## Estilo

- Código (clases, métodos, variables) en inglés; comentarios, Javadoc, docs y mensajes de error en español.
- Clases pequeñas, métodos cortos, sin código muerto ni comentarios obvios.
- Javadoc corto en casos de uso explicando la regla de negocio.
