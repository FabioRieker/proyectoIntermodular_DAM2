# Evidencias de sostenibilidad

Fabio Rieker tomó las mediciones principales el 9 de diciembre de 2026 con el backend local en HTTPS y una base de pruebas de 100 casos. Los valores originales están en [resultados.csv](resultados/resultados.csv) y los cuatro JSON de esa ejecución están en la misma carpeta. Ricardo Crespo repitió `medir.sh` el 10 de diciembre en una base nueva y obtuvo los mismos bytes. Ese mismo día añadió las [pruebas complementarias](#pruebas-complementarias). El [gráfico](grafico-medidas.png) se generó con los dos CSV.

| Comparación | Antes | Después | Reducción redondeada | Midió |
|---|---:|---:|---:|---|
| Una página de 100 casos y la primera página de 20 | 18.825 B | 3.950 B | 79 % | Fabio Rieker |
| El mismo JSON compacto de 20 casos, con gzip local de nivel 1 | 3.757 B | 648 B | 83 % | Fabio Rieker |
| Nueve recuentos con `size=1` y una petición al resumen del dashboard | 1.742 B | 192 B | 89 % | Ricardo Crespo |
| Una página de 100 casos para contar y una petición al resumen | 18.825 B | 192 B | 99 % | Fabio Rieker |

`sin_paginar.json` conserva el nombre de la ejecución de Fabio, pero es una página de 100 casos (`page=0&size=100`). Es el máximo que admite la API: con `size=101` responde 400.

`medir.sh` guarda el cuerpo HTTP con `curl` y cuenta sus bytes con `wc -c`. En las tres peticiones HTTP calcula también la media de diez tiempos con `time_total`. Los tiempos del CSV son de la ejecución local de Fabio. Para gzip selecciona del listado de 100 las 20 filas con el sufijo de identificador entre 0001 y 0020, las escribe como JSON compacto bajo `content` y comprime ese mismo fichero con `gzip -1 -c`.

El despliegue web tiene gzip configurado. [`desktop-client/nginx.conf`](../../desktop-client/nginx.conf) activa `gzip on` para `application/json`, con el nivel por defecto de nginx (1). El 83 % no se midió a través de ese nginx: es el resultado de comprimir en local el mismo JSON con `gzip -1`. Tampoco se midió el tiempo de compresión.

Para comprobar los bytes a partir de las evidencias guardadas:

```sh
wc -c resultados/sin_paginar.json resultados/paginado.json resultados/dashboard.json resultados/unicas20.json
gzip -1 -c resultados/unicas20.json | wc -c
cat resultados/complementarias/complementarias.csv
```

## Pruebas complementarias

Ricardo Crespo obtuvo estas cifras en la revisión del 10 de diciembre de 2026. En aquella ejecución solo guardó los totales. Ese mismo día las repitió con [medir_complementarias.sh](medir_complementarias.sh) sobre una base nueva preparada con `medir.sh`, y obtuvo los mismos valores. Los resultados están en [complementarias.csv](resultados/complementarias/complementarias.csv) y cada respuesta, en [resultados/complementarias/](resultados/complementarias/).

| Prueba | Peticiones | Bytes | Ficheros |
|---|---:|---:|---|
| Recorrer las cinco páginas de 20 | 5 | 19.092 | `pagina0.json` a `pagina4.json` |
| Recuentos con `size=1` leyendo `totalElements` | 9 | 1.742 | `severidad_*.json` y `estado_*.json` |
| Resumen del dashboard | 1 | 192 | `resumen.json` |
| `size=101` | 1 | — | HTTP 400 |

El escenario del dashboard parte de la guía de backend de Fabio del 28 de noviembre. Según la guía, el cliente pedía `GET /api/vulnerabilities?severity=X&size=1` por cada severidad y leía `totalElements`. La prueba aplica el mismo método a las 5 severidades y a los 4 estados para obtener las cifras por severidad y por estado de `/api/dashboard/summary`. El script comprueba que los nueve recuentos coinciden con el resumen. Además de los totales, el resumen devuelve los casos vencidos, que esos recuentos no cubren.

Recorrer las cinco páginas cuesta un 1,4 % más que la página de 100. La paginación solo ahorra si el usuario no pasa de las primeras páginas.

## Repetir en local

Usa una base PostgreSQL nueva y separada de las bases de desarrollo. Flyway aplicará el esquema y los usuarios de desarrollo al arrancar el backend. Genera el certificado local con `backend/generar-certificado.sh` si falta y configura `DB_URL`, `DB_USER`, `DB_PASSWORD` y `SSL_KEYSTORE_PASSWORD` en la terminal, con los valores de la base temporal y el certificado local. Arranca desde `backend/`:

```sh
SPRING_PROFILES_ACTIVE=ssl \
  FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev \
  bash ./mvnw spring-boot:run
```

Desde la raíz del repo, en Bash, introduce la contraseña de la cuenta ADMIN de desarrollo y usa un directorio de resultados separado. Las pruebas complementarias se ejecutan después, sobre la misma base:

```bash
read -rs -p 'Contraseña local de ADMIN: ' MEDICION_ADMIN_PASSWORD
export MEDICION_ADMIN_PASSWORD
OUT="$(mktemp -d)" sh docs/sostenibilidad/medir.sh .
OUT="$(mktemp -d)" sh docs/sostenibilidad/medir_complementarias.sh
unset MEDICION_ADMIN_PASSWORD
```

`API` toma por defecto `https://localhost:8443`. Los scripts usan `curl -k` para el certificado autofirmado local. Requieren `curl`, Python 3, `awk`, `wc` y `gzip`. `medir.sh` genera cinco lotes de 20 casos a partir de la demo. Cada repetición requiere una base vacía, porque conserva los códigos de catálogo e identificadores de esa ejecución. No se guarda la respuesta del login ni se incluyen credenciales en las evidencias.
