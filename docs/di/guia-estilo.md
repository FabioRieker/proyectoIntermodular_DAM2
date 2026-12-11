# Guía de estilo · VulnFollowUp

Guía visual común para la aplicación web (Desarrollo de Interfaces) y la app Android (PMDM).
Objetivo: cumplir las pautas **WCAG 2.1 nivel AA**.

## 1. Colores

| Uso | Color | Contraste con blanco | ¿Cumple AA (4.5:1)? |
|---|---|---|---|
| Primario (barra superior, botones) | `#1E3A8A` | 10.36:1 | Sí |
| Texto principal | `#111827` | 17.74:1 | Sí |
| Texto secundario | `#4B5563` | 7.56:1 | Sí |
| Fondo de la aplicación | `#F3F4F6` | — | — |
| Error | `#B91C1C` | 6.47:1 | Sí |
| Severidad CRÍTICA | `#B91C1C` | 6.47:1 | Sí |
| Severidad ALTA | `#C2410C` | 5.18:1 | Sí |
| Severidad MEDIA | `#A16207` | 4.92:1 | Sí |
| Severidad BAJA | `#15803D` | 5.02:1 | Sí |
| Severidad NINGUNA | `#4B5563` | 7.56:1 | Sí |

Herramienta de comprobación: WebAIM Contrast Checker (webaim.org/resources/contrastchecker).

Las etiquetas de severidad llevan **texto blanco sobre el color y el nombre escrito** (Critical, High...).
Nunca se usa solo el color para dar información (criterio WCAG 1.4.1), así las personas con daltonismo
también distinguen la severidad.

## 2. Tipografía

- Fuente: **Roboto** (la de Ionic por defecto), sans-serif.
- Títulos: 24 px · Subtítulos: 18 px · Texto: 16 px · Nunca menos de 14 px.

## 3. Componentes

| Componente | Estilo |
|---|---|
| Botón principal | Fondo `#1E3A8A`, texto blanco, mínimo 44×44 px (tamaño táctil) |
| Botón secundario | Borde `#1E3A8A`, fondo transparente (Export PDF, Export CSV, filtros) |
| Etiqueta de severidad | Badge redondeado, texto blanco en negrita |
| Tarjeta de indicador (KPI) | Fondo blanco, número grande en color primario; «Overdue» en rojo de error |
| Tarjeta | Fondo blanco, esquinas redondeadas de 8 px, sombra suave |
| Tabla | Cabecera gris `#E5E7EB`, filas separadas por una línea fina |
| Campo de formulario | Borde (outline) con la etiqueta encima del campo |
| Aviso sin conexión | Banda amarilla arriba del todo, con icono y texto oscuro |

## 4. Gráficos del dashboard

- **Barras por severidad:** cada barra usa el color de su severidad (apartado 1).
- **Anillo por estado:** Open `#1E3A8A`, Pending remediation `#A16207`, Resolved `#15803D`, Closed `#4B5563`.
- Debajo de los gráficos hay **dos tablas con los mismos datos**, para que la información no dependa solo
  del gráfico (lectores de pantalla y criterio 1.4.1).

## 5. Diseño adaptable (móvil)

- Por debajo de **992 px** de ancho (punto «lg» de Ionic), el menú lateral se oculta tras el botón ☰.
- Por debajo de **768 px**, las tablas pasan a **tarjetas**: cada fila se convierte en una tarjeta con el nombre de cada campo a la izquierda.
- Los filtros se pliegan detrás del botón **Show filters** para no ocupar la pantalla.
- Los indicadores del dashboard pasan de 4 columnas a 2.

## 6. Accesibilidad aplicada (WCAG 2.1 AA)

| Criterio | Cómo se cumple en VulnFollowUp |
|---|---|
| 1.4.3 Contraste mínimo | Todos los colores de texto superan 4.5:1 (tabla del apartado 1) |
| 1.4.1 Uso del color | La severidad se muestra con color **y** texto; los gráficos tienen tabla equivalente |
| 1.4.10 Reajuste del contenido | En móvil las tablas se ven como tarjetas, sin scroll horizontal |
| 2.1.1 Teclado | Formularios con `<form>`: se navega con Tab y se envía con Enter |
| 2.4.7 Foco visible | Contorno azul de 3 px en enlaces y botones con foco |
| 1.3.1 Información y relaciones | Tablas con `<th scope="col">`, títulos h1/h2 en orden |
| 3.3.1 Identificación de errores | Mensajes de error en texto, con `aria-live` para lectores de pantalla |
| 3.3.2 Etiquetas | Todos los campos tienen una etiqueta visible (`label`) |
| 4.1.3 Mensajes de estado | El estado de la auditoría y el aviso sin conexión usan `role="status"` |
