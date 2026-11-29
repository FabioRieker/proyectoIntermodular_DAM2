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
