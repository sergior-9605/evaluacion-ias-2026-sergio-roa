# Análisis del incidente — consulta y registro de reclamaciones (15–17 nov 2026)

## 1. Síntomas
- Desde la noche del 15 de noviembre la pantalla de consulta se congela o muestra «No fue posible cargar las reclamaciones».
- Registrar una reclamación tarda varios segundos o falla con 503.
- Propuesta del otro equipo: la causa es la avalancha del sismo; escalar de 4 a 8 instancias.

## 2. Causa raíz
**El despliegue v3.4.0 (15-nov 22:00, línea 30), no el volumen del sismo.** Ese despliegue introdujo dos cambios que juntos agotan las conexiones a la base de datos:

1. **Servidor — consulta N+1 sin paginar.** La nueva columna «deducible del evento» se calcula con una consulta por cada reclamación.
   - `GET COP-2024-00011` → `consultas_bd=11381` (1 de la lista + 11.380, una por fila), 14,9 s y 9,4 MB (línea 6).
   - `consulta=deducible_evento_reclamacion ejecuciones_ultimo_minuto=31877` (línea 7): cada consulta es barata (1 ms), pero son miles por petición.
   - Se devuelven **todas** las reclamaciones de la póliza: 11.380 filas (línea 8) y 7.012 (línea 11).
2. **Cliente — actualización automática y reintentos que multiplican la carga.**
   - La vista se recarga cada 20 s (línea 9), **también con la pestaña en segundo plano** (línea 10). Había 131 pestañas de consulta abiertas para 58 asesores (línea 12).
   - Tras el timeout de 15 s el navegador **reintenta de inmediato** (líneas 18 y 20), mientras el servidor sigue procesando la petición abandonada (línea 19: `cliente_cerro_conexion dur=15004ms consultas_bd=6120`). Cada reintento suma otra consulta pesada a la anterior.
   - El navegador además tarda 3,9 s en dibujar 11.380 filas (línea 8): la pantalla se congela.

**Cadena de fallo:** cada consulta de copropiedad retiene una conexión de BD entre 10 y 15 s → los pools de 50 conexiones por instancia se llenan (líneas 13 y 21) → la BD llega a 200/200 conexiones y rechaza otras 41 (líneas 14 y 22) → el **registro**, que es rápido (138 ms en la línea 4), espera conexión y falla con `503 sin_conexion_disponible` (líneas 23 y 24). La memoria también sufre: pausas de GC de 1,4 s con 3,5 de 4 GB (línea 16), por armar respuestas de 9 MB.

## 3. Hipótesis descartadas (con evidencia)
| Hipótesis | Por qué se descarta |
|---|---|
| **Avalancha de reclamaciones del sismo** | El sismo fue el 14-nov y ese día el p95 del GET era de 180 ms; el 15-nov, 210 ms. Se dispara a **6.900 ms el 16-nov**, primer día completo después de v3.4.0 (línea 27). Además solo hubo **214 POST por hora** (línea 12): no es una carga alta. |
| **Base de datos lenta o índice faltante** | La consulta de reclamaciones por póliza usa índice (`INDEX RANGE SCAN idx_reclamacion_poliza`) y tarda 46 ms con 11.380 filas y 31 ms con 7.012 (líneas 5 y 25). El problema es **cuántas** consultas, no cuánto tarda cada una. La CPU al 92 % (línea 14) es consecuencia. |
| **El registro (POST) es lento por sí mismo** | Sin contención responde en 121–138 ms (líneas 4 y 29). Solo es lento o falla cuando el pool está agotado (líneas 15 y 23). |
| **Pólizas individuales afectadas por su volumen** | Con 3 consultas, una individual tarda 2.460 ms en plena saturación (línea 17), contra 96 ms en condiciones normales (línea 2): es víctima de la contención, no causa. |
| **Escalar de 4 a 8 instancias** (propuesta) | **Lo empeoraría.** 8 × 50 = 400 conexiones posibles contra un máximo de 200 en la BD (línea 1): más rechazos y más presión sobre una BD ya al 92 % de CPU. No ataca la causa (11.381 consultas por petición). |

**Prueba a favor de la causa:** cuando bajan las pestañas de consulta abiertas de 131 a 14 (línea 28), el registro vuelve a 121 ms (línea 29), con el mismo volumen de reclamaciones.

## 4. Corrección por capa
| Capa | Corrección inmediata (mitigar) | Corrección definitiva |
|---|---|---|
| **Cliente (web)** | Desactivar la actualización automática o pausarla cuando la pestaña no está visible (`visibilitychange`). | Tabla paginada; reintentos con backoff exponencial y jitter, sin reintentar mientras la petición anterior sigue viva; cancelar la petición al cambiar de póliza. |
| **Servidor (api)** | Revertir v3.4.0 o quitar la columna de deducible del evento de la consulta. | Persistir el deducible aplicado al registrar (se calcula una vez) y leerlo en la consulta: una sola consulta, sin N+1. Paginación obligatoria con tamaño máximo. Timeout de consulta en el servidor para no seguir trabajando cuando el cliente ya se fue. |
| **Base de datos / operación** | No escalar instancias. Si se escala, bajar el pool por instancia para que instancias × pool ≤ máximo de la BD. | Pool dimensionado (pocas conexiones bien usadas rinden más que muchas compitiendo). `statement_timeout`. Alertas sobre conexiones activas y p95 por endpoint, y revisar consultas por petición en cada despliegue. |
| **Proceso** | — | Prueba de rendimiento con el volumen real de copropiedades antes de desplegar (el defecto solo aparece en pólizas grandes). |

## 5. Cómo lo previene este corte
- **Deducible persistido al registrar.** `deducible_aplicado` se guarda en la reclamación (`ClaimEntity`) y la consulta solo lo lee: no hay cálculo por fila al consultar.
- **Consulta paginada con número fijo de consultas.** `GET /polizas/{n}/reclamaciones?page=&size=` con `size` máximo 50 (`PolicyClaimsController`): siempre 3 consultas (póliza, página y conteo), sin importar cuántas reclamaciones tenga la póliza, con el índice `idx_reclamacion_poliza_ocurrencia (poliza_id, fecha_hora_ocurrencia DESC)`. La respuesta pesa kilobytes, no megabytes. Medición manual con el volumen generado: unos 30 ms para COP-2024-00011.
- **Pool y timeouts acotados.** Hikari con `maximum-pool-size` configurable (20 por defecto) y `connection-timeout` de 3 s: si algo se satura, falla rápido en vez de encadenar esperas.
- **Registro aislado y corto.** La transacción de registro bloquea solo la póliza afectada (`PESSIMISTIC_WRITE`) y dura milisegundos.
- **Cliente.** La pantalla nueva consume la paginación, no tiene actualización automática y la vista previa del deducible usa debounce y cancela la petición anterior.
- **Medición.** El comando de volumen genera las copropiedades con 11.380 y 7.012 reclamaciones para medir el p95 del GET en el peor caso (ver README).
