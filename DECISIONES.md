# Registro de decisiones — DS-FS-20261119-n98p
Inicio: 12:30 · Fin de la Parte 1: <hora> · Fin: <hora>

## Supuestos
| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|
| S-01 | El deducible de un evento sísmico se consume en el orden en que se registran las reclamaciones, y una reclamación ya registrada nunca se recalcula. | El valor neto informado en la llamada no puede cambiar después (riesgo de queja ante la Superintendencia). | Si el negocio exigiera repartir el deducible por orden de ocurrencia, habría que recalcular reclamaciones anteriores y avisar al asegurado. |
| S-02 | Un evento sísmico se define por póliza: la ventana de 72 h empieza en la ocurrencia de la primera reclamación de TERREMOTO de esa póliza que no cae en un evento anterior. | El enunciado define el evento respecto a "los movimientos que afectan el inmueble". | Si el evento lo definiera un catálogo oficial de sismos, se agregaría esa referencia en lugar de calcularlo por póliza. |
| S-03 | "Mismo daño" = misma póliza, amparo, fecha y hora de ocurrencia y documento del reportante. | Es lo que el asesor puede verificar en la llamada sin un identificador previo. | Si el negocio usara otro criterio, solo cambia la restricción única. |

## Decisiones

### D-01 Prevención de XSS en los endpoints
- **Tema:** seguridad
- **Contexto:** la reclamación recibe texto libre (descripción, nombre del reportante) que luego se muestra en la pantalla de consulta.
- **Alternativas consideradas:**
  - *Escapar o "limpiar" la entrada en el servidor* (p. ej. `escapeHtml4` sobre cada DTO). Pro: acepta cualquier texto. Contra: cambia los datos sin avisar, guarda texto escapado que luego se escapa dos veces, y el escape correcto depende de dónde se muestre.
  - *Sanitizar con OWASP Java HTML Sanitizer.* Pro: permite HTML seguro. Contra: el negocio no necesita HTML.
  - *Filtro global que revise todo el cuerpo.* Contra: se acopla al formato del JSON y da falsos positivos.
- **Decisión:** defensa en capas. Validación `@SafeText`, que rechaza HTML y vectores XSS con un 400; respuestas de error que no repiten el valor recibido; cabeceras CSP `default-src 'none'`, `nosniff`, `X-Frame-Options: DENY`; Angular codifica la salida por defecto.
- **Por qué:** un 400 es explícito y deja la base de datos limpia; las cabeceras cubren lo que se escape de la validación.
- **Consecuencias y trade-offs:** un texto legítimo con `<` se rechaza; es aceptable para descripciones de daños.
- **Dónde se ve:** `SafeText`, `SafeTextValidator`, `SecurityConfig`, `GlobalExceptionHandler`.

### D-02 Asesor simulado en lugar de autenticación real
- **Tema:** seguridad
- **Contexto:** el enunciado pide simular un asesor autenticado y no integrar un proveedor real.
- **Alternativas consideradas:**
  - *Login propio con usuario y contraseña.* Contra: fuera de alcance, y un login hecho a mano es un riesgo.
  - *Spring Security con OAuth2 Resource Server y un JWT de prueba.* Pro: más cercano a producción. Contra: consume tiempo de la prueba.
- **Decisión:** API sin estado y sin login; el asesor se simula con un header fijo `X-Asesor-Id`. CSRF desactivado porque no hay cookies de sesión.
- **Por qué:** cumple el enunciado sin gastar tiempo en algo que no se evalúa.
- **Consecuencias y trade-offs:** hoy cualquiera puede llamar la API. En producción: `oauth2ResourceServer().jwt()` con un proveedor de identidad (Azure AD, Cognito), el asesor sale del token y se autoriza por rol.
- **Dónde se ve:** `SecurityConfig`.

<!-- Plantilla para cada decisión nueva:
### D-0X <Título corto>
- **Tema:** stack | arquitectura | patrón | diseño | datos | seguridad | rendimiento | pruebas | operación | proceso | otro
- **Contexto:**
- **Alternativas consideradas:**
- **Decisión:**
- **Por qué:**
- **Consecuencias y trade-offs:**
- **Dónde se ve:**
-->

## Lo que dejé fuera y por qué

## Si tuviera más tiempo
