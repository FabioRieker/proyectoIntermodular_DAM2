# Informe de digitalización

**VulnFollowUp** · Digitalización Aplicada a los Sectores Productivos · 2.º DAM

## 1. El sector del cliente

Nuestros clientes son entidades financieras pequeñas y medianas: cooperativas de crédito, corredurías de seguros
y fintech. Es un sector muy digitalizado de cara al público, porque casi todas las operaciones se hacen ya por la
web o el móvil. Por dentro no siempre es así: muchas tareas de control se siguen llevando con hojas de cálculo y
correos.

Esa diferencia es un problema. Cuanto más depende el negocio de la tecnología, más daño hace una caída o un
ataque. Si falla la API de pagos, los clientes no pueden pagar. Además, parte de esa tecnología no es propia: la
nube, las copias de seguridad o el software los ponen otras empresas.

### Por qué la resiliencia digital es una prioridad

El Reglamento (UE) 2022/2554, conocido como **DORA**, se aplica desde el 17 de enero de 2025. Obliga a las
entidades financieras a poder resistir y recuperarse de los problemas tecnológicos, y a demostrarlo. Lo que más
afecta a este proyecto es:

| Lo que pide DORA | Cómo ayuda VulnFollowUp |
|---|---|
| Identificar los activos TIC y sus riesgos (art. 8) | Inventario de activos enlazados con sus vulnerabilidades |
| Corregir las vulnerabilidades y dejar constancia | Ciclo de remediación con responsable, fecha y evidencia |
| Probar la seguridad de los sistemas (arts. 24 y 25) | Análisis de dependencias lanzado desde la aplicación |
| Controlar a los proveedores TIC (art. 28) | Registro de proveedores con criticidad, contrato y revisión |

VulnFollowUp no certifica que una entidad cumpla DORA. Ordena la información que necesita para explicarlo.

## 2. Tecnologías habilitadoras

| Tecnología | Uso en el proyecto | Qué aporta |
|---|---|---|
| **API REST** | Web y móvil usan el mismo servidor | Un solo dato para todos, sin copias distintas |
| **Ciberseguridad** | JWT, roles, contraseñas con hash, Trivy en el CI | Cada persona ve y hace solo lo que le toca |
| **Automatización** | Escáner en segundo plano, importación JSON, CI/CD | Menos trabajo manual y menos errores al copiar |
| **Analítica de datos** | Totales por severidad y estado, filtros | Decidir con números y no por intuición |
| **Datos abiertos** | API pública de la NVD | Nota oficial de cada CVE, sin buscarla a mano |
| **Cloud y contenedores** | Imagen Docker preparada para la nube | Se instala igual en cualquier sitio |
| **Inteligencia artificial** | No se usa en el producto; está en la hoja de ruta | Podría proponer una primera clasificación |

Las tres más importantes son la API, la automatización y la ciberseguridad. Sin la API habría dos programas con
datos distintos. Sin automatización, la lista de vulnerabilidades quedaría anticuada. Y sin seguridad, la
herramienta sería un regalo para un atacante, porque contiene la lista de puntos débiles de la empresa.

## 3. Flujo de datos

![Flujo de datos de VulnFollowUp](flujo-datos.svg)

1. **Se generan.** Entran por cuatro sitios: ficheros JSON de carga inicial, lo que escribe el analista, los CVE
   que encuentra el escáner y los datos oficiales de la NVD.
2. **Se procesan.** Todo pasa por la API, que comprueba el rol, valida los datos (por ejemplo, que la nota
   coincida con el vector CVSS) y apunta quién hace cada cambio.
3. **Se guardan** en PostgreSQL. Las valoraciones y los cambios de estado no se sobrescriben: se añaden, y así
   queda el historial completo.
4. **Se usan** para decidir. Cada perfil obtiene la respuesta que necesita.

### Del dato a la decisión

| Dato guardado | Información | Decisión |
|---|---|---|
| Nota CVSS y activo afectado | "Hay 4 críticas, y están en la API de pagos" | Qué se arregla primero |
| Fecha objetivo y estado | "Hay casos vencidos sin resolver" | Reasignar o pedir más recursos |
| Proveedor de cada activo | "Este proveedor acumula los casos críticos" | Hablar con él o revisar el contrato |
| Historial de remediación | "Se resolvió tal día, con esta evidencia" | Responder a una auditoría |

## 4. Madurez digital: antes y después

Diagnóstico de la empresa ficticia del enunciado. Escala de 1 (manual) a 5 (automático y medido). Son
valoraciones nuestras, hechas comparando cómo se trabajaría sin la herramienta y con ella.

| Área | Antes | Nivel | Después | Nivel |
|---|---|:-:|---|:-:|
| Inventario de activos | Hoja de cálculo sin responsable claro | 2 | Base de datos con responsable y proveedor | 4 |
| Detección | Alguien lee un aviso y lo reenvía | 1 | Escáner con datos oficiales, lanzado a mano | 3 |
| Priorización | Según quién se queje más | 1 | Por nota CVSS, activo y fecha objetivo | 4 |
| Seguimiento | Correos sueltos | 1 | Estados, responsable y evidencia | 4 |
| Proveedores TIC | Contratos en una carpeta | 2 | Registro enlazado con los activos | 3 |
| Informes | Se montan a mano | 1 | Se generan desde la aplicación | 4 |
| **Media** | | **1,3** | | **3,7** |

No llegamos a 5 porque el escáner hay que lanzarlo a mano, no hay avisos automáticos y todavía no se mide cuánto
se tarda en resolver cada caso.

## 5. Hoja de ruta

| Plazo | Acción | Beneficio | Cómo se mide |
|---|---|---|---|
| Corto (0-3 meses) | Programar el escáner cada noche | Se detecta un CVE nuevo en un día | Días entre la publicación y la detección |
| Corto (0-3 meses) | Avisos por correo de casos críticos o vencidos | Nadie tiene que entrar a mirar | Casos vencidos al mes |
| Medio (3-9 meses) | Gráfico con el tiempo medio de resolución | Se ve si el equipo mejora | Días de media por severidad |
| Medio (6-12 meses) | IA que proponga prioridad y resumen, con revisión humana | Menos tiempo leyendo avisos técnicos | Propuestas aceptadas por el analista |
| Medio (6-12 meses) | Conexión con el gestor de tickets del cliente | No apuntar lo mismo dos veces | Casos creados automáticamente |

El orden tiene un motivo: primero tener datos fiables y al día, después medir, y solo entonces usar IA. Con datos
malos, la IA daría malas propuestas.

## 6. Riesgos y aspectos éticos

| Riesgo | Qué puede pasar | Medida |
|---|---|---|
| **Información sensible** | Una filtración enseña los puntos débiles del cliente | Roles, token con caducidad y HTTPS obligatorio en producción |
| **Datos personales** | Los correos de los empleados son datos personales (RGPD) | Guardar solo el correo de trabajo; en el proyecto, cuentas ficticias |
| **Vigilancia de empleados** | Usar el historial para puntuar a las personas | Es para seguir los casos, no para comparar trabajadores |
| **Dependencia de proveedores** | Si la NVD o la nube fallan, nos afecta | Sin NVD el análisis sigue; Docker y PostgreSQL permiten cambiar de nube |
| **Uso de IA** | Una mala clasificación retrasa un caso grave | La IA propone y una persona decide; no enviar datos del cliente a servicios externos sin permiso |
| **Exceso de confianza** | Pensar que sin hallazgos no hay riesgo | Explicar que el escáner solo ve dependencias conocidas |
| **Brecha digital** | Parte del equipo no se adapta | Interfaz sencilla, accesible y una formación corta |

## 7. Conclusión

VulnFollowUp no digitaliza el banco, que ya lo está. Digitaliza el **control** de esa tecnología: pasa de correos
y hojas de cálculo a un dato único, con responsable y con historial. El valor para el cliente es poder responder
en minutos a tres preguntas: qué riesgos tiene abiertos, quién los está resolviendo y qué pruebas hay.

## Fuentes

- Reglamento (UE) 2022/2554 (DORA): <https://eur-lex.europa.eu/eli/reg/2022/2554/oj>
- NIST, National Vulnerability Database: <https://nvd.nist.gov>
- FIRST, CVSS v3.1: <https://www.first.org/cvss/v3-1/>
