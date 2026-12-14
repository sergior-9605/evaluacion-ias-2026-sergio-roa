# Guía de extensión — agregar el detalle de una reclamación

Esta guía es para un desarrollador que llega nuevo al proyecto. Explica cómo agregar **el detalle de una reclamación** (backend y frontend) sin romper las dos cosas que más cuidan este corte:

1. **Las reglas de deducible.** El valor que se informó al asegurado en la llamada no puede cambiar.
2. **La protección de datos personales** (Ley 1581 de 2012). El documento y el teléfono del reportante nunca salen completos del servidor ni quedan en logs o en el navegador.

Lee primero el [README](README.md) para levantar el proyecto y [DECISIONES.md](DECISIONES.md) para entender por qué está hecho así.

---

## 1. Reglas que NO se pueden romper

| ❌ No hagas esto | ✅ Haz esto | Por qué |
|---|---|---|
| Recalcular el deducible o el valor neto al consultar. | Leer `deducible_aplicado` y el neto **guardados** en la reclamación. | El valor informado al asegurado no puede cambiar (D-08). Recalcular al consultar fue la causa del incidente (INCIDENTE.md). |
| Devolver `Reporter` o el número de documento/teléfono completos. | Usar `reporter.maskedDocumentNumber()` y `reporter.maskedPhone()` a través de `ClaimRestMapper` (`MaskedReporter`). | D-14. El dato completo no debe llegar al navegador. |
| Loguear el request, la entidad o el mensaje de una excepción de BD. | Loguear solo el número de reclamación y de póliza. Si necesitas el reportante, su `toString()` ya está enmascarado. | Un error de restricción de PostgreSQL incluye el documento (D-14). |
| Responder sin `Cache-Control: no-store`. | Usar el mismo helper de respuesta del controlador. | Los datos personales no deben quedar en la caché del navegador. |
| Guardar datos del reportante en `localStorage` / `sessionStorage`. | Mantenerlos solo en memoria del componente. | Requisito de datos personales del enunciado. |
| Hacer una consulta por cada fila o usar `@ManyToOne` / `@ElementCollection`. | Una consulta por número de reclamación con índice. | Evita N+1 (D-13). |
| Poner reglas de negocio en el controlador o en la entidad JPA. | Reglas en `domain`, orquestación en `application/usecase`. | Arquitectura hexagonal (D-03). |
| Aceptar texto sin validar. | `@SafeText` en todo parámetro de texto y patrón del número. | XSS (D-01). |

---

## 2. Backend paso a paso

Contrato propuesto (documentarlo en el README y en DECISIONES.md, porque amplía el contrato §4.2):

```
GET /polizas/{numeroPoliza}/reclamaciones/{numeroReclamacion}
200 → detalle de la reclamación (mismos campos del resumen + descripción y asesor que la registró)
400 → número con formato inválido
404 → la póliza no existe, o la reclamación no existe o no pertenece a esa póliza
```

Rutas de los archivos: `backend/src/main/java/com/ias/evaluacion/...`

### Paso 1 — Puerto (dominio)
En `domain/port/ClaimRepository.java` agrega:
```java
Optional<Claim> findByPolicyAndNumber(UUID policyId, String claimNumber);
```
No agregues dependencias de Spring en `domain`.

### Paso 2 — Adaptador de persistencia
- En `infrastructure/persistence/repository/ClaimJpaRepository.java`: `Optional<ClaimEntity> findByPolicyIdAndNumber(UUID policyId, String number);`
- Implementa el método del puerto en `infrastructure/persistence/adapter/ClaimRepositoryAdapter.java` usando `PersistenceMapper`, igual que `findByPolicy`.
- La columna `numero` ya tiene restricción única (`uq_reclamacion_numero`), que crea su índice: **no necesitas migración nueva**. Si agregas columnas, crea `V3__...sql` en `db/migration/` (nunca edites V1 ni V2).

### Paso 3 — Caso de uso
Crea `application/usecase/GetClaimDetailUseCase.java` siguiendo el estilo de `GetPolicyClaimsUseCase`:
1. Busca la póliza por número → si no existe, `ResourceNotFoundException`.
2. Busca la reclamación con `findByPolicyAndNumber` → si no existe, `ResourceNotFoundException` (mismo 404: no reveles si el número existe en otra póliza).
3. Devuelve el `Claim` **tal como está guardado**. No llames a `DeductibleCalculator`.

Regístralo como `@Bean` en `infrastructure/config/UseCaseConfig.java` (los casos de uso no llevan `@Service`).

### Paso 4 — REST
- DTO `infrastructure/entrypoint/rest/dto/ClaimDetailResponse.java` (record). Reutiliza `PolicyClaimsResponse.MaskedReporter` para el reportante.
- Mapeo en `ClaimRestMapper` (método `toDetail`), usando `maskedDocumentNumber()` y `maskedPhone()`.
- En `PolicyClaimsController` agrega:
  ```java
  @GetMapping("/{numeroReclamacion}")
  public ResponseEntity<ClaimDetailResponse> detail(
          @PathVariable @SafeText String numeroPoliza,
          @PathVariable @Pattern(regexp = "R-\\d{4}-\\d{6}", message = "...") String numeroReclamacion)
  ```
  Respóndelo con el helper `noStore(HttpStatus.OK)` del mismo controlador, que ya pone `Cache-Control: no-store`. Documenta con `@Operation` / `@ApiResponse`.
- Ahora que existe una URL de detalle, agrega la cabecera `Location` en el 201 del registro (D-18 lo dejó pendiente por esto).

### Paso 5 — Pruebas del backend
Sigue los ejemplos de `backend/src/test/java/com/ias/evaluacion/`:
- **Caso de uso** (con `InMemoryRepositories` y `TestData`): encuentra la reclamación; 404 si la póliza no existe; 404 si la reclamación es de otra póliza.
- **Integración** (como `PolicyClaimsControllerTest`):
  - 200 y el cuerpo trae `deducibleAplicado` y `valorNetoEstimado` **iguales a los del 201 del registro** (regla 1).
  - el número de documento y el teléfono vienen enmascarados (`******1287`) y el valor completo **no aparece** en el cuerpo (regla 2);
  - cabecera `Cache-Control: no-store`;
  - 400 con número inválido y con `<script>`;
  - 404 en los dos casos.
- Corre `./gradlew test` dentro de `backend/`.

---

## 3. Frontend paso a paso

Rutas: `frontend/src/app/claims/`

1. **Modelo:** agrega `ClaimDetail` en `claim.models.ts`, igual al DTO del backend.
2. **Servicio:** en `claims-api.service.ts` agrega `getClaimDetail(policyNumber, claimNumber)`. Usa `encodeURIComponent` en los segmentos de la URL. No guardes la respuesta en `localStorage` ni `sessionStorage`.
3. **Componente:** crea `claim-detail.component.ts/.html` (standalone).
   - Ábrelo desde una fila de la tabla de `policy-claims-page.component.html` con un `<button>` (no un `<div>` clicable), para que funcione con teclado.
   - Muestra deducible y neto **tal como vienen del servidor**, con los pipes de `format.pipes.ts`. No los recalcules en el cliente.
   - Muestra documento y teléfono como vienen (ya enmascarados).
   - Accesibilidad (WCAG 2.2 AA): título con `<h2>`; datos en `<dl>`; si se abre como diálogo, foco al abrir y al cerrar, cierre con `Esc`; estado de carga y errores en una región `aria-live`.
   - Errores: 404 → "La reclamación no existe"; error de red → mensaje claro y opción de reintentar **a mano** (sin reintentos automáticos inmediatos, ver INCIDENTE.md).
4. **Pruebas:** `claim-detail.component.spec.ts` con: muestra los valores del servidor, muestra el documento enmascarado, maneja el 404, y la revisión de accesibilidad con el helper `testing/axe.ts`, igual que los otros specs. Corre `npm test` dentro de `frontend/`.

---

## 4. Checklist antes del pull request
- [ ] `./gradlew test` (backend) y `npm test` (frontend) pasan.
- [ ] El detalle muestra el mismo deducible y neto que se informaron en el registro.
- [ ] Ningún test, log ni respuesta contiene el documento o el teléfono completos.
- [ ] La respuesta lleva `Cache-Control: no-store`.
- [ ] La revisión con axe no reporta violaciones.
- [ ] README actualizado (nuevo endpoint) y una entrada nueva en DECISIONES.md con su alternativa descartada.
- [ ] Commits pequeños: `feat(api): detalle de reclamación`, `feat(web): vista de detalle`, `test: ...`, `docs: ...`.

## 5. Si tienes dudas
- ¿Dónde vive cada cosa? → sección "Arquitectura" del README.
- ¿Por qué se hizo así? → DECISIONES.md (busca por el número D-XX).
- ¿Qué puede salir mal? → RIESGOS.md.
