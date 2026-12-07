# PSP: concurrencia y procesos

## 1. Tareas en segundo plano

Un análisis o un informe pueden tardar, así que no se ejecutan en el hilo de la petición HTTP. El servidor
responde `202 Accepted` con un `id` y el cliente pregunta por el estado cada pocos segundos.

| Tarea | Clase | Hilos | Proceso hijo |
|---|---|---|---|
| Análisis de dependencias | `ScanService` | `newSingleThreadExecutor()` | Trivy (`TrivyRunner`) |
| Informe de pendientes | `ReportService` | `newFixedThreadPool(2)` | Otra JVM con `ReportMain` (`ReportRunner`) |

Los hilos se crean con el servicio y se paran al cerrar el backend (`@PreDestroy` con `shutdownNow()`).

## 2. Recursos compartidos y cómo se protegen

| Recurso | Problema sin protección | Solución |
|---|---|---|
| Estado de una vulnerabilidad | Dos analistas guardan a la vez y se pierde un cambio | Control optimista con `@Version` |
| "Hay un análisis en curso" | Dos peticiones ven `false` y arrancan dos análisis | `AtomicBoolean.compareAndSet` |
| Datos de un análisis o informe | Una petición lee el objeto a medio escribir | Métodos `synchronized` |
| Lista de trabajos | Dos hilos modifican el mapa a la vez | `ConcurrentHashMap` |
| Límite de peticiones a la NVD | Se supera el límite y la NVD bloquea | `synchronized` y `wait()` en `NvdRateLimiter` |

## 3. La condición de carrera, paso a paso

Sin protección:

1. Ana y Luis leen el mismo caso.
2. Ana guarda un título nuevo.
3. Luis guarda una descripción nueva, pero escribe la fila entera con el título antiguo que leyó.
4. El cambio de Ana desaparece y nadie se entera.

Con `@Version`, cada caso tiene un número de versión. Hibernate guarda con
`UPDATE ... WHERE id = ? AND version = ?` y suma 1. El segundo `UPDATE` no encuentra la fila, la transacción
hace rollback y la API responde `409`: "Otro usuario ha modificado el registro, vuelve a cargarlo".

Además, el cliente envía la versión que estaba viendo. Así también se detecta el conflicto si Luis tenía
la pantalla abierta desde hacía media hora.

**Demostración** (con la base de datos levantada):

```bash
cd backend
./mvnw test -Dtest=ConcurrentUpdateTest
```

Salida. En la primera línea puede perderse el cambio de Ana o el de Luis, según qué hilo escriba el último:

```text
SIN protección -> cambio de Ana: true, cambio de Luis: false
CON @Version -> guardadas: 1, rechazadas (409): 1
```

### Alternativas descartadas

- **`synchronized` en el servicio:** solo funciona con un servidor. Con dos copias del backend, cada una
  tendría su propio bloqueo.
- **Bloqueo pesimista (`SELECT ... FOR UPDATE`):** la fila queda bloqueada mientras dura la transacción, y no
  sirve para el caso de la pantalla abierta, porque son dos peticiones distintas.

## 4. Ciclo de vida del proceso hijo

1. `ProcessBuilder.start()` lanza el proceso. El comando es una lista fija de la configuración: el usuario no
   puede añadir argumentos.
2. La salida va a un fichero temporal. Si se dejara en el pipe y nadie lo leyera, el proceso podría bloquearse.
3. `waitFor` espera con un tiempo máximo. Si se supera, se mata con `destroyForcibly()`.
4. Se comprueba el código de retorno. Si no es 0, el trabajo queda `FALLIDO` y el usuario ve el motivo.
5. Los ficheros temporales se borran siempre (`finally`).

## 5. Logs de ejemplo

Informe generado por el proceso hijo (ejecución real, 7 de diciembre de 2026):

```text
INFO [pool-2-thread-1] ReportService : Informe ea4160ed-9c40-42a1-8e3e-7c981629febc empezado
INFO [pool-2-thread-1] ReportRunner  : Proceso hijo del informe lanzado (pid 76)
INFO [pool-2-thread-1] ReportRunner  : Proceso hijo 76 terminado con código 0. Salida: Leídas 20 vulnerabilidades
Informe CSV y HTML generado
INFO [pool-2-thread-1] ReportService : Informe ea4160ed-9c40-42a1-8e3e-7c981629febc completado
```

Los logs no incluyen contraseñas ni tokens.
