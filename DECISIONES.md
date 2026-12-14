# Registro de decisiones — DS-FS-20261119-n98p
Inicio: 12:30 · Fin de la Parte 1: 13:38 · Fin: <hora>

## Supuestos
| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|
| S-01 | El deducible de un evento sísmico se consume en el orden en que se registran las reclamaciones; una reclamación ya registrada nunca se recalcula. | El valor neto informado en la llamada no puede cambiar después (queja ante la Superintendencia). | Si se exigiera repartir por orden de ocurrencia, habría que recalcular reclamaciones anteriores y avisar al asegurado. |
| S-02 | El evento sísmico se calcula por póliza: la ventana de 72 h empieza en la ocurrencia de la primera reclamación de TERREMOTO que no cae en un evento anterior. A las 72 h exactas empieza un evento nuevo. | El enunciado habla de "los movimientos que afectan el inmueble". | Si existiera un catálogo oficial de sismos, el evento se tomaría de ahí. |
| S-03 | Un movimiento reportado tarde, anterior a un evento ya registrado y a menos de 72 h de él, se une a ese evento. | Evita dos deducibles para el mismo sismo. | Se crearía un evento nuevo y se cobraría otro deducible. |
| S-04 | "Mismo daño" = misma póliza, amparo, ocurrencia (al minuto, hora de Bogotá) y documento del reportante. | Es lo que el asesor puede verificar en la llamada; una misma llamada repetida rara vez coincide al segundo. | Solo cambia la restricción única y la búsqueda del duplicado. |
| S-05 | El deducible aplicado nunca supera la pérdida (pérdida de 600.000 → deducible 600.000, neto 0). | El valor neto nunca es negativo según el glosario. | — |
| S-06 | Redondeo al peso, mitad hacia arriba. | Los valores viajan sin decimales. | Cambia la regla de redondeo en `DeductibleCalculator`. |
| S-07 | El fin de vigencia incluye todo el último minuto (hasta 23:59:59). | El glosario dice "hasta las 23:59". | — |
| S-08 | El año del número `R-AAAA-NNNNNN` es el del registro y el consecutivo no se reinicia cada año. | Evita colisiones sin lógica de reinicio. | Secuencia por año. |
| S-09 | El NIT se valida solo en formato (9 dígitos + DV), no el cálculo del dígito de verificación. | Tiempo de la prueba. | Agregar el algoritmo módulo 11 en `DocumentType`. |
| S-10 | Documento y teléfono se guardan completos en la base: se necesitan para detectar duplicados. El cifrado en reposo queda fuera. | Tiempo de la prueba. | Cifrado de columna o hash para la comparación de duplicados. |
| S-11 | Las rutas no llevan `/api/v1`. | Así está definido el contrato §4.2. | Agregar el prefijo y versionar. |

## Decisiones

### D-01 Prevención de XSS en los endpoints
- **Tema:** seguridad
- **Contexto:** la reclamación recibe texto libre (descripción, nombre) que luego se muestra en la pantalla de consulta.
- **Alternativas consideradas:** *escapar o "limpiar" la entrada en el servidor* (cambia los datos sin avisar, guarda texto escapado que luego se escapa dos veces); *OWASP Java HTML Sanitizer* (solo útil si el negocio necesitara HTML); *filtro global sobre el cuerpo* (falsos positivos, acoplado al JSON).
- **Decisión:** defensa en capas: `@SafeText` rechaza HTML y vectores XSS con 400; los errores no repiten el valor recibido (también el campo `instance` del ProblemDetail, que traía la URL pedida); cabeceras CSP `default-src 'none'`, `nosniff`, `X-Frame-Options: DENY`; Angular codifica la salida.
- **Por qué:** un 400 es explícito y deja la base limpia; las cabeceras cubren lo que se escape de la validación.
- **Consecuencias y trade-offs:** un texto legítimo con `<` se rechaza; aceptable para descripciones de daños.
- **Dónde se ve:** `SafeText`, `SafeTextValidator`, `SecurityConfig`, `GlobalExceptionHandler`, `ProblemDetailInstanceAdvice`.

### D-02 Asesor simulado en lugar de autenticación real
- **Tema:** seguridad
- **Contexto:** el enunciado pide simular un asesor autenticado.
- **Alternativas consideradas:** *login propio* (fuera de alcance y riesgoso); *OAuth2 Resource Server con un JWT de prueba* (más cercano a producción, pero consume tiempo).
- **Decisión:** API sin estado; el asesor se simula con la cabecera `X-Asesor-Id`. CSRF desactivado porque no hay cookies de sesión.
- **Por qué:** cumple el enunciado sin gastar tiempo en algo que no se evalúa.
- **Consecuencias y trade-offs:** hoy cualquiera puede llamar la API. En producción: `oauth2ResourceServer().jwt()` con el proveedor de identidad corporativo; el asesor sale del token y se autoriza por rol.
- **Dónde se ve:** `SecurityConfig`, `PolicyClaimsController`.

### D-03 Arquitectura hexagonal en un solo módulo
- **Tema:** arquitectura
- **Contexto:** el corte debe quedar listo para que otro desarrollador lo extienda sin romper las reglas de deducible.
- **Alternativas consideradas:** *capas clásicas controller/service/repository* (más rápido, pero ata el negocio a JPA); *varios módulos Gradle* (fuerza la regla de dependencias al compilar, pero es costoso para 2 h).
- **Decisión:** paquetes `domain` (Java puro), `application/usecase` e `infrastructure`; los casos de uso se registran como `@Bean`.
- **Por qué:** las reglas de deducible quedan aisladas y se prueban sin Spring.
- **Consecuencias y trade-offs:** más clases (mappers, puertos). La regla de dependencias se cumple por convención, no por el compilador.
- **Dónde se ve:** `backend/src/main/java/com/ias/evaluacion`, `UseCaseConfig`.

### D-04 PostgreSQL con docker-compose; H2 solo para pruebas
- **Tema:** stack / datos
- **Contexto:** hay que medir el rendimiento con el volumen real y usar bloqueos y secuencias.
- **Alternativas consideradas:** *solo H2* (no muestra el comportamiento real de `FOR UPDATE`, índices ni volumen); *Testcontainers* (más fiel, pero más lento y exige Docker para las pruebas).
- **Decisión:** PostgreSQL 16 en docker-compose (puerto 5433, porque el 5432 lo usa un Postgres local) para ejecutar y medir; H2 en modo PostgreSQL para las pruebas automáticas.
- **Por qué:** pruebas rápidas sin dependencias, y medición sobre el motor real.
- **Consecuencias y trade-offs:** H2 puede diferir de Postgres en detalles de bloqueo; en CI se usaría Testcontainers.
- **Dónde se ve:** `docker-compose.yml`, `application.yml`.

### D-05 Esquema con Flyway e Hibernate en modo validate
- **Tema:** datos
- **Contexto:** se necesitan índices, secuencias, CHECK y restricciones únicas controladas.
- **Alternativas consideradas:** *`ddl-auto=update`* (sin control de índices ni secuencias, y sin historial).
- **Decisión:** migraciones `V1__esquema.sql` y `V2__datos_iniciales.sql` (datos de §4.1 y condiciones de deducible); Hibernate solo valida.
- **Por qué:** el esquema es explícito, versionado y revisable.
- **Consecuencias y trade-offs:** cada cambio de modelo exige una migración.
- **Dónde se ve:** `backend/src/main/resources/db/migration/`.

### D-06 Condiciones de deducible en una tabla, sin caché
- **Tema:** diseño
- **Contexto:** el área técnica ajusta las condiciones con vigencia inmediata, sin publicar versiones.
- **Alternativas consideradas:** *valores en código o en `application.yml`* (exigen desplegar); *tabla con caché* (más rápido, pero el cambio no aplica de inmediato).
- **Decisión:** tabla `condicion_deducible` con columna `version`, leída en cada cálculo.
- **Por qué:** cumple la vigencia inmediata; la consulta por llave es barata.
- **Consecuencias y trade-offs:** una consulta extra por registro. Falta auditoría de quién cambió qué.
- **Dónde se ve:** `DeductibleConditionEntity`, `DeductibleConditionRepositoryAdapter`, README (cómo ajustarlas).

### D-07 Strategy por método de cálculo, elegido por la configuración
- **Tema:** patrón
- **Contexto:** cada amparo calcula el deducible distinto y las reglas pueden cambiar.
- **Alternativas consideradas:** *un `switch` por amparo* (cada cambio toca el mismo método); *una estrategia por amparo* (duplica lógica cuando dos amparos calculan igual).
- **Decisión:** estrategias por método (`PORCENTAJE_PERDIDA`, `PORCENTAJE_VALOR_ASEGURADO_POR_EVENTO`) en un `EnumMap`; el método de cada amparo lo dice la tabla.
- **Por qué:** un amparo nuevo que calcule como otro existente no necesita código (abierto/cerrado).
- **Consecuencias y trade-offs:** un método de cálculo nuevo sí requiere una estrategia nueva.
- **Dónde se ve:** `DeductibleCalculator`, `LossPercentageDeductibleStrategy`, `SeismicEventDeductibleStrategy`.

### D-08 Deducible del evento sísmico consumido en orden de registro
- **Tema:** diseño
- **Contexto:** el deducible de terremoto se cobra una vez por evento de 72 h y se descuenta de la suma de pérdidas.
- **Alternativas consideradas:** *recalcular todas las reclamaciones del evento* (cambiaría el valor ya informado); *tabla de eventos aparte* (una entidad más de las permitidas).
- **Decisión:** cada reclamación guarda `evento_sismico_inicio`; se suma con una consulta agregada e indexada lo ya aplicado en el evento; aplicado = min(pérdida, deducible del evento − ya aplicado).
- **Por qué:** el valor informado nunca cambia y no se agregan entidades.
- **Consecuencias y trade-offs:** el orden de registro define quién absorbe el deducible (supuesto S-01).
- **Dónde se ve:** `SeismicEventDeductibleStrategy`, `SeismicEventRow`, índice `idx_reclamacion_poliza_evento`.

### D-09 Bloqueo pesimista de la póliza al registrar
- **Tema:** datos / concurrencia
- **Contexto:** dos registros simultáneos de la misma póliza podrían descontar dos veces el deducible del evento.
- **Alternativas consideradas:** *optimistic locking* (los dos registros no modifican la misma fila, así que no lo detecta); *bloquear la tabla* (frena todas las pólizas).
- **Decisión:** `SELECT … FOR UPDATE` (`PESSIMISTIC_WRITE`) sobre la póliza dentro de la transacción del registro.
- **Por qué:** serializa solo los registros de esa póliza; la transacción dura milisegundos.
- **Consecuencias y trade-offs:** en copropiedades con muchos registros simultáneos, esperas cortas.
- **Dónde se ve:** `PolicyJpaRepository`, prueba de dos registros concurrentes.

### D-10 Duplicados idempotentes
- **Tema:** diseño / datos
- **Contexto:** si el asegurado vuelve a llamar por el mismo daño no debe quedar otra reclamación.
- **Alternativas consideradas:** *responder 409* (el asesor no recibe el valor que ya se informó); *no controlarlos* (incumple el enunciado).
- **Decisión:** búsqueda del mismo daño dentro de la transacción bloqueada, con restricción única `uq_reclamacion_mismo_dano` como segunda barrera; responde 200 con la reclamación existente. La ocurrencia se trunca al minuto (S-04).
- **Por qué:** el asesor informa el mismo valor de la primera llamada.
- **Consecuencias y trade-offs:** si el asegurado da otra hora, no se detecta como duplicado.
- **Dónde se ve:** `RegisterClaimUseCase.findSameDamage`, `V1__esquema.sql`.

### D-11 Vista previa con `?simular=true` y 409 si cambió el valor
- **Tema:** diseño / integración
- **Contexto:** el formulario debe mostrar deducible y neto antes de guardar, y el valor informado debe coincidir con el registrado.
- **Alternativas consideradas:** *calcular en el cliente* (duplica reglas y no conoce el deducible ya consumido del evento); *endpoint aparte* (más superficie de API, el enunciado limita a 2); *validar solo la versión de condiciones* (no detecta que otro registro consumió el deducible del evento).
- **Decisión:** el mismo POST con `simular=true` ejecuta el mismo flujo en una transacción de solo lectura. Al guardar se envían `versionCondiciones` y `valorNetoInformado`; si no coinciden con lo vigente → 409.
- **Por qué:** un solo cálculo para vista previa y registro; nunca se registra un valor distinto del informado sin avisar.
- **Consecuencias y trade-offs:** amplía el contrato con 2 campos opcionales (documentado en el README). La vista previa valida solo amparo, fecha y valor (grupo `OnRegistration` para el resto).
- **Dónde se ve:** `PolicyClaimsController`, `OnRegistration`, `DeductiblePreviewResponse`.

### D-12 Número de reclamación con secuencia de BD
- **Tema:** datos
- **Contexto:** formato `R-AAAA-NNNNNN` sin repetidos con concurrencia.
- **Alternativas consideradas:** *`max()+1`* (genera números repetidos con concurrencia).
- **Decisión:** secuencia `seq_numero_reclamacion`, empieza en 872 (la existente es R-2026-000871).
- **Por qué:** atómica y sin bloqueos.
- **Consecuencias y trade-offs:** puede dejar huecos si una transacción falla.
- **Dónde se ve:** `V1__esquema.sql`, `ClaimNumber`.

### D-13 Consulta paginada con número fijo de consultas
- **Tema:** rendimiento
- **Contexto:** copropiedades con hasta 11.400 reclamaciones; el incidente se originó por cargar todas con N+1.
- **Alternativas consideradas:** *devolver todas las filas* (la causa del incidente); *`@ManyToOne` / `@ElementCollection`* (riesgo de N+1 y carga perezosa).
- **Decisión:** `size` ≤ 50, orden por ocurrencia descendente, índice `(poliza_id, fecha_hora_ocurrencia DESC)`. Siempre 3 consultas: póliza, página y conteo. La reclamación guarda el id de la póliza sin asociación JPA; los amparos van en una columna.
- **Por qué:** el costo no depende del tamaño de la póliza. Medición manual: ~30 ms para COP-2024-00011.
- **Consecuencias y trade-offs:** el conteo cuesta en pólizas grandes; se podría cambiar por paginación por cursor.
- **Dónde se ve:** `ClaimRepositoryAdapter.findByPolicy`, `ClaimJpaRepository`.

### D-14 Enmascaramiento de datos personales en el servidor
- **Tema:** seguridad
- **Contexto:** Ley 1581: documento y teléfono solo con los últimos 4 dígitos, sin quedar en logs ni en el navegador.
- **Alternativas consideradas:** *enmascarar en el cliente* (el dato completo ya habría viajado al navegador).
- **Decisión:** máscara de longitud fija (`******1287`) desde el servidor, `toString` enmascarado, `Cache-Control: no-store`, y los logs de errores no incluyen el mensaje de la BD (un error de restricción de Postgres trae el documento).
- **Por qué:** el valor completo nunca sale del servidor.
- **Consecuencias y trade-offs:** el valor completo sigue en la BD (S-10).
- **Dónde se ve:** `Reporter`, `ClaimRestMapper`, `PolicyClaimsController`, `GlobalExceptionHandler`.

### D-15 Reglas de formato y mensajes en el dominio
- **Tema:** diseño
- **Contexto:** los mensajes de validación deben ser los mismos en cliente y servidor.
- **Alternativas consideradas:** *mensajes repetidos en cada anotación* (se desincronizan).
- **Decisión:** reglas y textos en `DocumentType` y `ClaimMessages`; los DTOs los reutilizan.
- **Por qué:** un solo lugar en el servidor para copiar al cliente.
- **Consecuencias y trade-offs:** el cliente los copia; pendiente que los tome del servidor.
- **Dónde se ve:** `ClaimMessages`, `DocumentType`, `ValidDocumentValidator`.

### D-16 Pool de conexiones pequeño con timeout corto
- **Tema:** rendimiento / operación
- **Contexto:** el incidente agotó 4 × 50 conexiones contra un máximo de 200 en la BD.
- **Alternativas consideradas:** *pool de 50 por instancia* (el del incidente).
- **Decisión:** 20 conexiones por instancia (configurable con `DB_POOL_SIZE`) y `connection-timeout` de 3 s.
- **Por qué:** con consultas de milisegundos, pocas conexiones bastan, y si algo se satura falla rápido en vez de encadenar esperas.
- **Consecuencias y trade-offs:** al escalar hay que respetar instancias × pool ≤ máximo de la BD.
- **Dónde se ve:** `application.yml`.

### D-17 Comando de volumen con inserts por lotes
- **Tema:** pruebas / rendimiento
- **Contexto:** el corte debe generar el volumen real con un comando para medir.
- **Alternativas consideradas:** *guardar con JPA fila por fila* (minutos en vez de segundos).
- **Decisión:** perfil `seed-volumen` con `JdbcTemplate.batchUpdate` en lotes de 1.000, `reWriteBatchedInserts`, semilla fija e idempotente. Resultado: 61.400 pólizas, 38 copropiedades y 288.140 reclamaciones en 56 s.
- **Por qué:** rápido, repetible y no duplica si se corre de nuevo.
- **Consecuencias y trade-offs:** los datos son sintéticos.
- **Dónde se ve:** `VolumeSeedRunner`, README.

### D-18 Sin cabecera `Location` en el 201
- **Tema:** integración
- **Contexto:** REST recomienda `Location` en el 201.
- **Alternativas consideradas:** *agregar un endpoint de detalle* (el enunciado limita a 2 endpoints).
- **Decisión:** el 201 devuelve el cuerpo con el número de reclamación, sin `Location`.
- **Por qué:** no existe una URL de detalle a la cual apuntar.
- **Consecuencias y trade-offs:** cuando exista el detalle (ver GUIA-EXTENSION.md), se agrega `Location`.
- **Dónde se ve:** `PolicyClaimsController`.

<!-- Plantilla para cada decisión nueva:
### D-XX <Título corto>
- **Tema:** stack | arquitectura | patrón | diseño | datos | seguridad | rendimiento | pruebas | operación | proceso | otro
- **Contexto:**
- **Alternativas consideradas:**
- **Decisión:**
- **Por qué:**
- **Consecuencias y trade-offs:**
- **Dónde se ve:**
-->

## Lo que dejé fuera y por qué
- Script formal de p95 y revisión de accesibilidad con axe: van con la Parte 2.

## Si tuviera más tiempo
- Testcontainers con PostgreSQL real en las pruebas.
- Cifrado en reposo de documento y teléfono.
- Auditoría de cambios en `condicion_deducible`.
- Validación del dígito de verificación del NIT.
