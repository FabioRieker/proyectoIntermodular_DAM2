# Evidencias de sostenibilidad

Fabio Rieker tomó las mediciones el 9 de diciembre de 2026 con el backend local en HTTPS y una base de pruebas de 100 casos. Los valores originales están en [resultados.csv](resultados/resultados.csv) y los cuatro JSON de esa ejecución están en la misma carpeta. El [gráfico](grafico-medidas.png) se actualizó con el CSV.

| Comparación | Antes | Después | Reducción redondeada |
|---|---:|---:|---:|
| Una respuesta de 100 casos y la primera página de 20 | 18.825 B | 3.950 B | 79 % |
| El mismo JSON compacto de 20 casos, con gzip local de nivel 1 | 3.757 B | 648 B | 83 % |
| Descargar el listado de 100 casos para contar y pedir solo el resumen | 18.825 B | 192 B | 99 % |

El script guarda el cuerpo HTTP con `curl` y cuenta sus bytes con `wc -c`. En las tres peticiones HTTP calcula también la media de diez tiempos con `time_total`. Los tiempos son de la ejecución local de Fabio. Para gzip selecciona del listado de 100 las 20 filas con el sufijo de identificador entre 0001 y 0020, las escribe como JSON compacto bajo `content` y comprime ese mismo fichero con `gzip -1 -c`. No mide gzip a través de nginx ni el tiempo de compresión.

Para comprobar los bytes a partir de las evidencias guardadas:

```sh
wc -c resultados/sin_paginar.json resultados/paginado.json resultados/dashboard.json resultados/unicas20.json
gzip -1 -c resultados/unicas20.json | wc -c
```

## Repetir en local

Usa una base PostgreSQL nueva y separada de las bases de desarrollo. Flyway aplicará el esquema y los usuarios de desarrollo al arrancar el backend. Genera el certificado local con `backend/generar-certificado.sh` si falta y configura `DB_URL`, `DB_USER`, `DB_PASSWORD` y `SSL_KEYSTORE_PASSWORD` en la terminal, con los valores de la base temporal y el certificado local. Arranca desde `backend/`:

```sh
SPRING_PROFILES_ACTIVE=ssl \
  FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/dev \
  bash ./mvnw spring-boot:run
```

Desde la raíz del repo, en Bash, introduce la contraseña de la cuenta ADMIN de desarrollo y usa un directorio de resultados separado:

```bash
read -rs -p 'Contraseña local de ADMIN: ' MEDICION_ADMIN_PASSWORD
export MEDICION_ADMIN_PASSWORD
OUT="$(mktemp -d)" sh docs/sostenibilidad/medir.sh .
unset MEDICION_ADMIN_PASSWORD
```

`API` toma por defecto `https://localhost:8443`. El script usa `curl -k` para el certificado autofirmado local. Requiere `curl`, Python 3, `awk`, `wc` y `gzip`. Genera cinco lotes de 20 casos a partir de la demo. Cada repetición requiere una base vacía, porque conserva los códigos de catálogo e identificadores de esa ejecución. No se guarda la respuesta del login ni se incluyen credenciales en las evidencias.
