#!/bin/sh
# Pruebas complementarias de Ricardo Crespo sobre la base que deja medir.sh.
# Uso: API=https://localhost:8443 OUT=/ruta/nueva sh medir_complementarias.sh
# Ejecutar justo después de medir.sh, con la misma base de 100 casos.
set -eu
export LC_ALL=C
API=${API:-https://localhost:8443}
OUT=${OUT:-resultados/complementarias}
: "${MEDICION_ADMIN_PASSWORD:?Exporta MEDICION_ADMIN_PASSWORD con la contraseña local de prueba}"
mkdir -p "$OUT"

# -k permite usar el certificado autofirmado del entorno local.
TOKEN=$(
    python3 -c 'import json, os; print(json.dumps({"email":"admin@vulnfollowup.local","password":os.environ["MEDICION_ADMIN_PASSWORD"]}))' |
    curl -fsSk "$API/api/auth/login" -H 'Content-Type: application/json' --data-binary @- |
    python3 -c 'import json, sys; token = json.load(sys.stdin)["token"]; assert token; print(token)'
)
H="Authorization: Bearer $TOKEN"

bajar() {
    curl -fsSk "$API$2" -H "$H" -o "$OUT/$1.json"
    wc -c < "$OUT/$1.json"
}

echo 'prueba;peticiones;bytes;http' > "$OUT/complementarias.csv"

# recorro las cinco páginas de 20 para ver lo que cuesta llegar a los 100 casos
total=0
for p in 0 1 2 3 4; do
    total=$((total + $(bajar "pagina$p" "/api/vulnerabilities?page=$p&size=20")))
done
echo "recorrido_5_paginas_de_20;5;$total;200" >> "$OUT/complementarias.csv"

# así contaba el cliente según la guía del 28/11: una página de un caso por filtro y se lee totalElements
total=0
n=0
for s in CRITICA ALTA MEDIA BAJA NINGUNA; do
    total=$((total + $(bajar "severidad_$s" "/api/vulnerabilities?severity=$s&size=1")))
    n=$((n + 1))
done
for e in ABIERTA PENDIENTE_DE_REMEDIACION RESUELTA CERRADA; do
    total=$((total + $(bajar "estado_$e" "/api/vulnerabilities?status=$e&size=1")))
    n=$((n + 1))
done
echo "recuentos_con_size_1;$n;$total;200" >> "$OUT/complementarias.csv"
echo "resumen_dashboard;1;$(bajar resumen /api/dashboard/summary);200" >> "$OUT/complementarias.csv"

# compruebo que los nueve recuentos dan las mismas cifras que el resumen
python3 - "$OUT" <<'PY'
import json
import sys
from pathlib import Path

out = Path(sys.argv[1])
summary = json.loads((out / "resumen.json").read_text(encoding="utf-8"))
for group, prefix in (("bySeverity", "severidad_"), ("byStatus", "estado_")):
    for key, value in summary[group].items():
        counted = json.loads((out / f"{prefix}{key}.json").read_text(encoding="utf-8"))["totalElements"]
        if counted != value:
            raise SystemExit(f"{key}: el recuento da {counted} y el resumen {value}")
PY

# el tope por página es 100, así que size=101 tiene que dar 400
code=$(curl -sSk -o /dev/null -w '%{http_code}' "$API/api/vulnerabilities?page=0&size=101" -H "$H")
echo "tope_size_101;1;;$code" >> "$OUT/complementarias.csv"
cat "$OUT/complementarias.csv"
