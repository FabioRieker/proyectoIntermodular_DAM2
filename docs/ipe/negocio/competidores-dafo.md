# Análisis de competidores y DAFO

## 1. Tres competidores

| | **Tenable One Vulnerability Management** | **DefectDojo** | **ServiceNow · Digital Resilience Third-party Information Register** | **VulnFollowUp** |
|---|---|---|---|---|
| Qué hace | Gestión de vulnerabilidades: escaneo de activos y priorización | Gestión de vulnerabilidades de código abierto: centraliza y sigue los hallazgos de muchos escáneres | Registro de proveedores TIC para DORA dentro de la plataforma ServiceNow | Vulnerabilidades + proveedores TIC (DORA) en una sola herramienta |
| Cliente típico | Empresa mediana y grande | Equipos técnicos de seguridad y DevSecOps | Gran empresa que ya usa ServiceNow | Entidad financiera pequeña o mediana |
| Precio | Por activo. Precio de lista publicado: 3.700 $/año por 100 activos (37 $ por activo) | Community: gratis (código abierto). Pro: 100 $/mes + 0,15 $ por hallazgo procesado | Sin precio público: requiere licencias IRM Professional o TPRM de ServiceNow | 79 €/mes (50 activos) o 199 €/mes (200 activos) |
| Puntos fuertes | Líder del mercado y gran base de datos de vulnerabilidades | Gratuito, muy extendido y compatible con más de 160 escáneres | Genera el *Register of Information* (RoI) que pide DORA, listo para el supervisor | Une las dos necesidades de DORA, es sencillo y barato |
| Puntos débiles | Caro para una pyme; no gestiona proveedores TIC ni DORA | Exige saber instalarlo y mantenerlo; no gestiona proveedores DORA | Muy caro y solo tiene sentido si ya tienes ServiceNow; no gestiona vulnerabilidades técnicas | Marca desconocida y menos funciones avanzadas |

**Fuentes** (consultadas el 10/12/2026; comprobar antes de entregar porque los precios cambian):
- Tenable: guía de precios de underdefense.com (2026), con los precios de la página de compra de Tenable.
- DefectDojo: defectdojo.com (página de precios y de DefectDojo Pro).
- ServiceNow: documentación oficial de *Digital Resilience Third-party Information Register* (servicenow.com/docs).

**Conclusión:** los competidores cubren **o** las vulnerabilidades técnicas **o** el registro de proveedores TIC, y los que cubren DORA están pensados para grandes empresas. El hueco de VulnFollowUp es la entidad pequeña que necesita las dos cosas a la vez, a un precio asumible.

## 2. DAFO

| | **Positivo** | **Negativo** |
|---|---|---|
| **Interno** | **Fortalezas:** une vulnerabilidades y proveedores TIC; web y Android con un solo código (Ionic + Capacitor); coste de infraestructura y licencias casi nulo (código abierto); seguridad desde el diseño (JWT, roles, HTTPS, escaneo en el pipeline); estándares abiertos (CVSS, CVE, Trivy). | **Debilidades:** equipo pequeño y sin experiencia comercial; marca desconocida; menos funciones que los líderes (por ejemplo, no escanea redes); sin certificaciones como ISO 27001, que los bancos suelen pedir a sus proveedores. |
| **Externo** | **Oportunidades:** DORA es obligatorio desde el 17 de enero de 2025 y afecta a miles de entidades en la UE; cada año se publican más CVE; las entidades pequeñas buscan soluciones asequibles; ayudas públicas a la digitalización de pymes. | **Amenazas:** los grandes fabricantes pueden lanzar versiones baratas para pymes; un proveedor nuevo genera desconfianza en el sector financiero; cambios en la normativa o en los formatos del supervisor; ataques contra la propia plataforma, que guarda información sensible. |
