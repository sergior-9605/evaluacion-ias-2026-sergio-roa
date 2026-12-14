# Enunciado del reto

# Prueba técnica — Desarrollador de Software (full-stack) — DS-FS-20261119-n98p

## 1. Antes de empezar

- Tienes 120 minutos desde que abres este documento. Registra en DECISIONES.md la hora de inicio, la hora en que terminaste la Parte 1 y la hora de fin.
- Lee todo el enunciado antes de empezar. Las tres partes son obligatorias.
- Tiempo sugerido: Parte 1 30 min · Parte 2 25 min · Parte 3 20 min · DECISIONES.md 12 min.
- Si el tiempo no alcanza, trabaja en este orden: Parte 1, Parte 2, Parte 3. Entrega lo que tengas y explica en DECISIONES.md qué faltó y cómo lo resolverías.
- No se espera: más de un corte vertical; diseño visual propio de alta fidelidad; despliegue en la nube; integración con proveedores reales de autenticación; más endpoints, pantallas o entidades de los indicados.
- Si algo es ambiguo, no preguntes: decide, documenta el supuesto en DECISIONES.md y sigue.
- Se valora la solución más adecuada para el contexto descrito: rendimiento, seguridad, mantenibilidad y buenas prácticas. Que funcione no basta.

## 2. Contexto de negocio

Morada Segura es una aseguradora de vivienda colombiana con 61.400 pólizas individuales de hogar y 38 de copropiedad, concentradas en Santander. Ante un daño, el asegurado o la administración llama al centro de contacto y un asesor registra la reclamación durante la llamada. El valor neto que el asesor informa en esa llamada crea una expectativa: si después cambia, la queja llega a la Superintendencia Financiera. El 14 de noviembre de 2026, a las 03:12, un sismo de magnitud 5,6 sacudió el área metropolitana de Bucaramanga, con réplicas en los días siguientes. La versión actual del módulo la construyó otro equipo.

## 3. Objetivo

Construir un corte vertical nuevo del registro de reclamaciones, con reglas de deducible correctas, datos personales protegidos y rendimiento adecuado al volumen real; analizar el incidente de la versión actual y dejar el corte listo para extenderlo.

## 4. Datos iniciales y glosario

Estos son los únicos insumos de la prueba. No necesitas buscar información externa.

### 4.1 Datos de ejemplo

Fecha y hora actual de referencia para tus datos y pruebas: 2026-11-19 10:00, hora de Colombia. Los valores están en pesos colombianos.

Pólizas (carga inicial):

| Número | Tipo | Inmueble | Ciudad | Valor asegurado del inmueble | Amparos contratados | Inicio de vigencia | Fin de vigencia |
|---|---|---|---|---|---|---|---|
| HOG-2026-00315 | INDIVIDUAL | Apartamento | Bucaramanga | 380.000.000 | INCENDIO, TERREMOTO, DANOS_AGUA | 2026-03-01 | 2027-02-28 |
| HOG-2025-01877 | INDIVIDUAL | Casa | Piedecuesta | 520.000.000 | INCENDIO, TERREMOTO, DANOS_AGUA, HURTO | 2025-12-15 | 2026-12-14 |
| HOG-2026-00902 | INDIVIDUAL | Apartamento | Floridablanca | 245.000.000 | INCENDIO, DANOS_AGUA, HURTO | 2026-05-10 | 2027-05-09 |
| COP-2024-00011 | COPROPIEDAD | Conjunto Torres del Parque (412 unidades) | Bucaramanga | 68.000.000.000 | INCENDIO, TERREMOTO, DANOS_AGUA | 2026-01-01 | 2026-12-31 |
| COP-2025-00004 | COPROPIEDAD | Edificio Mirador de Cabecera (186 unidades) | Bucaramanga | 31.500.000.000 | INCENDIO, TERREMOTO, DANOS_AGUA | 2026-04-01 | 2027-03-31 |

Reclamación existente:

| Número | Póliza | Amparo | Ocurrencia | Pérdida estimada | Reportante | Teléfono | Estado |
|---|---|---|---|---|---|---|---|
| R-2026-000871 | HOG-2025-01877 | DANOS_AGUA | 2026-07-02 06:40 | 2.400.000 | CC 63541287, Marta Lucía Pinzón Ardila | 3157782140 | CERRADA |

Reclamaciones que llegarán por el centro de contacto esta semana (úsalas en tus pruebas):

| # | Póliza | Amparo | Ocurrencia | Pérdida estimada |
|---|---|---|---|---|
| 1 | HOG-2026-00315 | TERREMOTO | 2026-11-14 03:12 | 6.800.000 |
| 2 | HOG-2026-00315 | TERREMOTO | 2026-11-16 21:40 | 4.500.000 |
| 3 | HOG-2026-00902 | TERREMOTO | 2026-11-14 03:12 | 12.000.000 |
| 4 | HOG-2025-01877 | DANOS_AGUA | 2026-11-17 14:00 | 3.200.000 |
| 5 | HOG-2026-00315 | TERREMOTO | 2026-11-17 08:05 | 2.000.000 |

Volumen en producción: las pólizas individuales tienen en promedio 0,3 reclamaciones (máximo 8). Las 38 pólizas de copropiedad guardan su histórico desde 2014 y la administración reporta un daño por unidad o zona común: tienen entre 900 y 11.400 reclamaciones cada una (COP-2024-00011 tiene 11.380 y COP-2025-00004 tiene 7.012; de ellas, 2.940 y 1.870 llegaron después del sismo). En días normales se registran unas 300 reclamaciones; desde el sismo, unas 2.600 al día. Tu corte debe poder generar este volumen con un comando para medir el rendimiento.

Extracto de registros de la versión actual en producción, 17 de noviembre (api = servidor, db = base de datos, web = telemetría del navegador, ops = operación):

```
01 2026-11-17T08:30:02.118-05:00 ops  INFO  configuracion instancias_api=4 pool_bd_por_instancia=50 bd_max_conexiones=200
02 2026-11-17T08:30:04.512-05:00 api  INFO  GET /polizas/HOG-2026-00315/reclamaciones 200 dur=96ms consultas_bd=4 bytes=1960
03 2026-11-17T08:30:04.640-05:00 web  INFO  vista=consulta poliza=HOG-2026-00315 descarga=104ms render=27ms
04 2026-11-17T08:31:10.233-05:00 api  INFO  POST /polizas/HOG-2025-01877/reclamaciones 201 dur=138ms
05 2026-11-17T08:31:42.871-05:00 db   INFO  consulta=reclamaciones_por_poliza plan=INDEX RANGE SCAN idx_reclamacion_poliza filas=11380 dur=46ms
06 2026-11-17T08:31:57.090-05:00 api  INFO  GET /polizas/COP-2024-00011/reclamaciones 200 dur=14870ms consultas_bd=11381 bytes=9420113
07 2026-11-17T08:31:57.095-05:00 db   INFO  consulta=deducible_evento_reclamacion ejecuciones_ultimo_minuto=31877 dur_promedio=1ms
08 2026-11-17T08:32:12.404-05:00 web  WARN  vista=consulta poliza=COP-2024-00011 descarga=15302ms render=3912ms filas=11380
09 2026-11-17T08:32:12.410-05:00 web  INFO  vista=consulta poliza=COP-2024-00011 actualizacion_automatica=20s
10 2026-11-17T08:32:32.415-05:00 web  INFO  vista=consulta poliza=COP-2024-00011 actualizacion_automatica pestana=segundo_plano
11 2026-11-17T08:32:40.660-05:00 api  INFO  GET /polizas/COP-2025-00004/reclamaciones 200 dur=9844ms consultas_bd=7013 bytes=5803420
12 2026-11-17T08:33:05.021-05:00 ops  INFO  ultima_hora POST=214 GET=1870 asesores_conectados=58 pestanas_consulta_abiertas=131
13 2026-11-17T08:33:18.774-05:00 api  WARN  pool_bd instancia=api-2 activas=50/50 espera=2870ms
14 2026-11-17T08:33:19.002-05:00 db   WARN  conexiones activas=197/200 cpu=92%
15 2026-11-17T08:33:21.447-05:00 api  WARN  POST /polizas/HOG-2026-00315/reclamaciones 201 dur=3310ms
16 2026-11-17T08:33:24.118-05:00 api  WARN  gc pausa=1380ms heap_usado=3.5GB/4GB
17 2026-11-17T08:33:30.903-05:00 api  INFO  GET /polizas/HOG-2025-01877/reclamaciones 200 dur=2460ms consultas_bd=3 bytes=1712
18 2026-11-17T08:33:44.560-05:00 web  ERROR vista=consulta poliza=COP-2025-00004 error=timeout(15000ms) intento=1/3
19 2026-11-17T08:33:44.571-05:00 api  INFO  GET /polizas/COP-2025-00004/reclamaciones cliente_cerro_conexion dur=15004ms consultas_bd=6120
20 2026-11-17T08:33:44.580-05:00 web  INFO  vista=consulta poliza=COP-2025-00004 reintento inmediato intento=2/3
21 2026-11-17T08:33:52.330-05:00 api  WARN  pool_bd instancia=api-1 activas=50/50 espera=5010ms
22 2026-11-17T08:33:52.990-05:00 db   WARN  conexiones activas=200/200 rechazadas=41
23 2026-11-17T08:33:57.341-05:00 api  ERROR POST /polizas/HOG-2026-00902/reclamaciones 503 dur=5022ms error=sin_conexion_disponible
24 2026-11-17T08:33:57.350-05:00 web  ERROR vista=registro error=503 mensaje="No fue posible registrar la reclamacion"
25 2026-11-17T08:34:10.008-05:00 db   INFO  consulta=reclamaciones_por_poliza plan=INDEX RANGE SCAN idx_reclamacion_poliza filas=7012 dur=31ms
26 2026-11-17T08:34:14.802-05:00 web  ERROR vista=consulta poliza=COP-2025-00004 error=timeout(15000ms) intento=3/3 mensaje="No fue posible cargar las reclamaciones"
27 2026-11-17T08:36:00.000-05:00 ops  INFO  p95_GET_reclamaciones 2026-11-14=180ms 2026-11-15=210ms 2026-11-16=6900ms
28 2026-11-17T08:40:12.512-05:00 ops  INFO  asesores_conectados=55 pestanas_consulta_abiertas=14
29 2026-11-17T08:41:30.118-05:00 api  INFO  POST /polizas/HOG-2025-01877/reclamaciones 201 dur=121ms
30 2026-11-17T08:45:00.000-05:00 ops  INFO  despliegues recientes: v3.4.0 2026-11-15 22:00 (consulta: columna deducible del evento por reclamacion y actualizacion automatica de la vista)
```

### 4.2 Contrato de API o sistema bajo prueba

El cliente y el servidor se comunican con JSON. Las fechas y horas viajan en ISO 8601 con zona horaria; los valores, en pesos colombianos sin decimales.

POST /polizas/{numeroPoliza}/reclamaciones registra una reclamación.

- Cuerpo: amparo, fechaHoraOcurrencia, valorEstimadoPerdida, descripcion (máximo 500 caracteres) y reportante (tipoDocumento, numeroDocumento, nombre, telefono).
- 201: numeroReclamacion (formato R-AAAA-NNNNNN), estado REGISTRADA, deducibleAplicado y valorNetoEstimado.
- 400: datos inválidos, con la lista de campos y el mensaje de cada uno.
- 404: la póliza no existe.
- 422: la póliza no cubre la reclamación, con el motivo.

GET /polizas/{numeroPoliza}/reclamaciones devuelve el resumen de la póliza (número, tipo, inmueble, ciudad, valor asegurado del inmueble, amparos contratados, inicio y fin de vigencia) y sus reclamaciones recientes. Cada reclamación incluye número, amparo, fecha y hora de ocurrencia, valor estimado de la pérdida, deducible aplicado, valor neto estimado, estado y los datos del reportante.

Puedes ampliar el contrato si tu diseño lo necesita; documenta el cambio.

### 4.3 Glosario del dominio

- Póliza individual: cubre una vivienda (casa o apartamento) de un propietario.
- Póliza de copropiedad: cubre la estructura y las zonas comunes de un conjunto o edificio sometido a propiedad horizontal; las reclamaciones las reporta la administración.
- Amparo: riesgo cubierto por la póliza (INCENDIO, TERREMOTO, DANOS_AGUA o HURTO). Solo se pueden reclamar los amparos contratados.
- Período de cobertura: desde las 00:00 del inicio de vigencia hasta las 23:59 del fin de vigencia. Una ocurrencia fuera de ese período no tiene cobertura.
- Fecha de ocurrencia: fecha y hora en que pasó el daño, según quien reporta. No puede ser posterior al momento del registro.
- Deducible: parte de la pérdida que asume el asegurado. Condiciones vigentes del área técnica: INCENDIO y DANOS_AGUA, 10 % del valor de la pérdida con mínimo de 1.000.000; HURTO, 15 % del valor de la pérdida con mínimo de 1.000.000; TERREMOTO, 2 % del valor asegurado del inmueble, una sola vez por evento sísmico.
- Evento sísmico: los movimientos sísmicos que afectan el inmueble dentro de las 72 horas siguientes al primero se consideran un solo evento; un movimiento posterior a esas 72 horas inicia un evento nuevo. El deducible del evento se descuenta de la suma de las pérdidas reclamadas en ese evento.
- Valor neto estimado: valor estimado de la pérdida menos el deducible que le corresponde, nunca negativo. El ajustador lo confirma después en la visita.
- Tipos de documento del reportante: CC (cédula de ciudadanía, 6 a 10 dígitos), CE (cédula de extranjería, 6 a 10 dígitos), NIT (9 dígitos y dígito de verificación, para administraciones), PA (pasaporte, 6 a 9 caracteres alfanuméricos).
- Teléfono: celular colombiano de 10 dígitos que empieza por 3.
- Hora del negocio: todas las fechas y horas del negocio están en hora de Colombia (UTC-5, sin horario de verano).


## 5. Lo que debes resolver

### 5.1 Parte 1: Corte vertical: API y persistencia (30 min)

Construir desde cero los 2 endpoints y las 2 entidades descritos, con sus reglas de negocio y pruebas.

El primer endpoint registra la reclamación: valida los datos, determina si la póliza la cubre, calcula deducible y valor neto estimado y asigna el número. Si el asegurado vuelve a llamar por el mismo daño, no debe quedar una reclamación nueva. El segundo alimenta la pantalla de la Parte 2. Las entidades son póliza y reclamación; el reportante es parte de la reclamación. Incluye un comando que cargue 4.1 y genere el volumen descrito.

Entregables de esta parte: código del servidor, pruebas del servidor, README.md.

### 5.2 Parte 2: Corte vertical: interfaz (25 min)

Construir la pantalla y el formulario que consumen tu API, con validación coherente en cliente y servidor, accesibilidad WCAG 2.2 AA y protección de los datos sensibles en ambas capas.

El asesor busca la póliza, ve su resumen y sus reclamaciones recientes, y registra la reclamación. La coordinadora del centro de contacto pidió que el formulario muestre el deducible y el valor neto estimado mientras se diligencia, antes de guardar, para informarlos al asegurado en la llamada. Los mensajes de validación son los mismos en cliente y servidor. La pantalla debe responder bien con copropiedades.

Entregables de esta parte: código del cliente, pruebas del cliente.

### 5.3 Parte 3: Incidente, riesgos y extensión (20 min)

Analizar el incidente descrito, que cruza cliente y servidor, registrar los riesgos técnicos y dejar una guía para que un desarrollador junior extienda el corte.

Desde la noche del 15 de noviembre, la pantalla de consulta de la versión actual (mismo contrato de 4.2) se congela o muestra «No fue posible cargar las reclamaciones», y registrar una reclamación tarda varios segundos o falla. El líder del otro equipo lo atribuye a la avalancha de reclamaciones del sismo y propone pasar de 4 a 8 instancias del servidor. Con los registros de 4.1 explica la causa raíz, las hipótesis descartadas con su evidencia, la corrección por capa y cómo la previene tu corte. Los riesgos llevan probabilidad, impacto y mitigación. La guía debe permitir que un desarrollador junior agregue el detalle de una reclamación sin romper las reglas de deducible ni la protección de datos.

Entregables de esta parte: INCIDENTE.md, RIESGOS.md, GUIA-EXTENSION.md.


## 6. Requisitos no funcionales y restricciones

- Rendimiento local con el volumen de 4.1: registro con p95 menor a 300 ms; consulta con p95 menor a 800 ms en la póliza con más reclamaciones; primeros resultados en pantalla en menos de 2 segundos.
- Carga: 300 reclamaciones por hora en días de sismo y 60 asesores simultáneos.
- El área técnica ajusta las condiciones de deducible con vigencia inmediata, sin publicar nuevas versiones de las aplicaciones. El valor informado al asegurado en la llamada debe coincidir con el registrado.
- Datos personales (Ley 1581 de 2012): el número de documento y el teléfono del reportante se muestran en cualquier pantalla solo con sus últimos 4 dígitos. El valor completo no puede quedar en registros (logs) ni en el navegador (almacenamiento local, de sesión o caché).
- Accesibilidad WCAG 2.2 AA; funciona en Google Chrome, Microsoft Edge y Mozilla Firefox.
- Stack a tu elección entre las tecnologías de IAS (Java, C#, Python o TypeScript; Spring Boot, .NET o Django; Angular, React o Vue; base de datos relacional o MongoDB), ejecutable localmente.
- Sin autenticación real: simula un asesor autenticado y documenta cómo se integraría.

## 7. Verificación y calidad

Tu entrega debe incluir pruebas automatizadas que se ejecuten con un solo comando documentado en el README, y al menos una verificación no funcional: una medición de rendimiento del endpoint más exigido y una revisión automática de accesibilidad de la pantalla. Indica en DECISIONES.md qué probaste, qué no y por qué.

## 8. Registro de decisiones

DECISIONES.md es obligatorio y se evalúa tanto como la solución. Registra cada decisión que tomes, no solo las grandes: tecnología, arquitectura, patrones, diseño, datos, seguridad, rendimiento, pruebas y lo que decidiste no hacer. Para cada una explica qué alternativas consideraste y por qué elegiste la tuya en este contexto. En la sustentación tendrás que defender cada decisión registrada.

```markdown
# Registro de decisiones — DS-FS-20261119-n98p
Inicio: <hora> · Fin de la Parte 1: <hora> · Fin: <hora>

## Supuestos
| # | Supuesto | Por qué lo asumí | Qué cambiaría si es falso |
|---|---|---|---|

## Decisiones
### D-01 <Título corto>
- **Tema:** stack | arquitectura | patrón | diseño | datos | seguridad | rendimiento | pruebas | operación | proceso | otro
- **Contexto:** qué problema o restricción obliga a decidir.
- **Alternativas consideradas:** al menos dos, con pros y contras en este contexto.
- **Decisión:** qué elegí.
- **Por qué:** la razón determinante, con datos del enunciado si aplica.
- **Consecuencias y trade-offs:** qué gano, qué sacrifico, qué deuda acepto.
- **Dónde se ve:** archivo, componente, commit o artefacto.

(Una entrada por cada decisión: no solo las grandes. Incluye lo que decidiste no hacer.)

## Lo que dejé fuera y por qué

## Si tuviera más tiempo
```

## 9. Uso de IA

Puedes usar asistentes de IA durante la prueba. No necesitas entregar tus conversaciones con la IA.
Ten presente que la evaluación no termina con la entrega. En una sustentación de 30 minutos, sin asistencia de IA, tendrás que:
- explicar tu solución de memoria y recorrerla sin ayuda;
- defender cada decisión de DECISIONES.md y las alternativas que descartaste;
- adaptar tu solución en vivo a un cambio que se te planteará;
- responder por cualquier parte de lo que entregaste.

Lo que no puedas explicar o defender en la sustentación no cuenta como evidencia, aunque esté en la entrega. Usa la IA como apoyo, pero toma tú cada decisión y asegúrate de entender todo lo que entregas.

## 10. Criterio de completitud

Tu prueba está completa cuando se cumple todo lo siguiente:
- Parte 1: Los endpoints responden según las reglas de negocio y sus pruebas pasan con un solo comando.
- Parte 2: La pantalla y el formulario funcionan contra tu API, la validación es coherente en ambas capas y las pruebas pasan.
- Parte 3: INCIDENTE.md ubica la causa raíz en la capa correcta con evidencia y GUIA-EXTENSION.md permite extender el corte sin ayuda.
- DECISIONES.md registra cada decisión con sus alternativas y las tres horas.

Una parte incompleta se evalúa por lo que muestra; lo que no alcanzaste a hacer se explorará en la sustentación.

## 11. Entrega

Entrega un repositorio Git con commits pequeños y descriptivos (la historia de commits se revisa) y un README con los comandos para instalar, ejecutar y probar.

Archivos obligatorios:
- `README.md`
- `DECISIONES.md`
- `INCIDENTE.md`
- `RIESGOS.md`
- `GUIA-EXTENSION.md`

