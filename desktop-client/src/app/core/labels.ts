// El backend usa valores en español (ABIERTA, CRITICA...). En pantalla se muestran en inglés.

export const STATUS_LABELS: { [key: string]: string } = {
  ABIERTA: 'Open',
  PENDIENTE_DE_REMEDIACION: 'Pending remediation',
  RESUELTA: 'Resolved',
  CERRADA: 'Closed'
};

export const SEVERITY_LABELS: { [key: string]: string } = {
  CRITICA: 'Critical',
  ALTA: 'High',
  MEDIA: 'Medium',
  BAJA: 'Low',
  NINGUNA: 'None'
};

// Para recorrer las opciones en los filtros
export const STATUS_VALUES = Object.keys(STATUS_LABELS);
export const SEVERITY_VALUES = Object.keys(SEVERITY_LABELS);

// Estados a los que se puede pasar desde cada estado (las mismas reglas que RemediationService del backend)
export const STATUS_TRANSITIONS: { [key: string]: string[] } = {
  ABIERTA: ['PENDIENTE_DE_REMEDIACION'],
  PENDIENTE_DE_REMEDIACION: ['ABIERTA', 'RESUELTA'],
  RESUELTA: ['PENDIENTE_DE_REMEDIACION', 'CERRADA'],
  CERRADA: []
};

// Valores que usa el backend para los activos
export const ASSET_TYPES = ['API', 'APLICACION', 'APLICACION_WEB', 'ALMACENAMIENTO', 'BASE_DE_DATOS', 'SERVIDOR'];
export const ASSET_ENVIRONMENTS = ['PRODUCCION', 'PREPRODUCCION', 'PRUEBAS'];
