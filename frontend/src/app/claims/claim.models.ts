/**
 * Modelos del contrato REST (espejo de los DTO en
 * backend/src/main/java/com/ias/evaluacion/infrastructure/entrypoint/rest/dto).
 * Fechas: ISO-8601 con desfase (OffsetDateTime) o fecha (LocalDate) como string.
 */
export type Coverage = 'INCENDIO' | 'TERREMOTO' | 'DANOS_AGUA' | 'HURTO';
export type DocumentType = 'CC' | 'CE' | 'NIT' | 'PA';
export type PolicyType = 'INDIVIDUAL' | 'COPROPIEDAD';
export type ClaimStatus = 'REGISTRADA' | 'CERRADA';

export const COVERAGE_LABELS: Record<Coverage, string> = {
  INCENDIO: 'Incendio',
  TERREMOTO: 'Terremoto',
  DANOS_AGUA: 'Daños por agua',
  HURTO: 'Hurto',
};

export const DOCUMENT_TYPE_LABELS: Record<DocumentType, string> = {
  CC: 'Cédula de ciudadanía',
  CE: 'Cédula de extranjería',
  NIT: 'NIT',
  PA: 'Pasaporte',
};

export interface ReporterRequest {
  tipoDocumento: DocumentType | null;
  numeroDocumento: string;
  nombre: string;
  telefono: string;
}

export interface RegisterClaimRequest {
  amparo: Coverage | null;
  fechaHoraOcurrencia: string | null;
  valorEstimadoPerdida: number | null;
  descripcion?: string;
  reportante?: ReporterRequest;
  versionCondiciones?: number;
  valorNetoInformado?: number;
}

export interface RegisteredClaimResponse {
  numeroReclamacion: string;
  estado: ClaimStatus;
  deducibleAplicado: number;
  valorNetoEstimado: number;
  versionCondiciones: number;
  eventoSismicoInicio: string | null;
}

export interface DeductiblePreviewResponse {
  deducibleAplicado: number;
  valorNetoEstimado: number;
  versionCondiciones: number;
  eventoSismicoInicio: string | null;
}

export interface PolicySummary {
  numero: string;
  tipo: PolicyType;
  inmueble: string;
  ciudad: string;
  valorAseguradoInmueble: number;
  amparos: Coverage[];
  inicioVigencia: string;
  finVigencia: string;
}

/** Documento y teléfono llegan YA enmascarados desde el servidor (******1287). */
export interface MaskedReporter {
  tipoDocumento: DocumentType;
  numeroDocumento: string;
  nombre: string;
  telefono: string;
}

export interface ClaimSummary {
  numero: string;
  amparo: Coverage;
  fechaHoraOcurrencia: string;
  valorEstimadoPerdida: number;
  deducibleAplicado: number;
  valorNetoEstimado: number;
  estado: ClaimStatus;
  reportante: MaskedReporter;
}

export interface ClaimPage {
  contenido: ClaimSummary[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface PolicyClaimsResponse {
  poliza: PolicySummary;
  reclamaciones: ClaimPage;
}

/** ProblemDetail (RFC 7807) del GlobalExceptionHandler; `errors` solo en 400. */
export interface FieldErrorResponse {
  field: string;
  message: string;
}

export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
  errors?: FieldErrorResponse[];
}
