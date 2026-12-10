#!/bin/sh
# Método de Fabio Rieker, con credenciales externas y comprobación de los errores HTTP.
# Uso: API=https://localhost:8443 OUT=/ruta/nueva sh medir.sh /ruta/al/repo
# Ejecutar contra una base de pruebas vacía con los usuarios de desarrollo.
set -eu
export LC_ALL=C
REPO=${1:-.}
API=${API:-https://localhost:8443}
OUT=${OUT:-resultados}
: "${MEDICION_ADMIN_PASSWORD:?Exporta MEDICION_ADMIN_PASSWORD con la contraseña local de prueba}"
mkdir -p "$OUT"

python3 - "$REPO/data/vulnerabilities.json" "$OUT" <<'PY'
import json
import sys
from pathlib import Path

rows = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
if len(rows) != 20:
    raise SystemExit("Se esperaban 20 casos de origen para los cinco lotes")
for batch in range(5):
    cases = [dict(row, identifier=f"VFU-SOS-{batch * 20 + i + 1:04d}") for i, row in enumerate(rows)]
    file = Path(sys.argv[2]) / f"lote{batch + 1}.json"
    file.write_text(json.dumps(cases, ensure_ascii=False), encoding="utf-8")
PY

# -k permite usar el certificado autofirmado del entorno local.
TOKEN=$(
    python3 -c 'import json, os; print(json.dumps({"email":"admin@vulnfollowup.local","password":os.environ["MEDICION_ADMIN_PASSWORD"]}))' |
    curl -fsSk "$API/api/auth/login" -H 'Content-Type: application/json' --data-binary @- |
    python3 -c 'import json, sys; token = json.load(sys.stdin)["token"]; assert token; print(token)'
)
H="Authorization: Bearer $TOKEN"
curl -fsSk "$API/api/catalog/import" -H "$H" \
    -F "providers=@$REPO/data/providers.json" -F "assets=@$REPO/data/assets.json" > /dev/null
for n in 1 2 3 4 5; do
    curl -fsSk "$API/api/vulnerabilities/import" -H "$H" -F "file=@$OUT/lote$n.json" > /dev/null
done

medir() {
    curl -fsSk "$API$2" -H "$H" -o "$OUT/$1.json"
    bytes=$(wc -c < "$OUT/$1.json")
    tiempos=$(
        for i in 1 2 3 4 5 6 7 8 9 10; do
            curl -fsSk -o /dev/null -w '%{time_total}\n' "$API$2" -H "$H" || exit 1
        done
    )
    ms=$(printf '%s\n' "$tiempos" | awk '{s+=$1} END {printf "%.1f", s/NR*1000}')
    printf '%s;%s;%s\n' "$1" "$bytes" "$ms"
}

echo 'prueba;bytes;ms_medio' > "$OUT/resultados.csv"
medir sin_paginar '/api/vulnerabilities?page=0&size=100' >> "$OUT/resultados.csv"
medir paginado '/api/vulnerabilities?page=0&size=20' >> "$OUT/resultados.csv"
medir dashboard '/api/dashboard/summary' >> "$OUT/resultados.csv"

python3 - "$OUT" <<'PY'
import json
import sys
from pathlib import Path

out = Path(sys.argv[1])
response = json.loads((out / "sin_paginar.json").read_text(encoding="utf-8"))
rows = [row for row in response["content"] if int(row["identifier"][-4:]) <= 20]
if len(response["content"]) != 100 or len(rows) != 20:
    raise SystemExit("No se obtuvieron 100 casos y los 20 del primer lote")
(out / "unicas20.json").write_text(
    json.dumps({"content": rows}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
)
PY
echo "sin_gzip_20;$(wc -c < "$OUT/unicas20.json");" >> "$OUT/resultados.csv"
echo "con_gzip_20;$(gzip -1 -c "$OUT/unicas20.json" | wc -c);" >> "$OUT/resultados.csv"
cat "$OUT/resultados.csv"
