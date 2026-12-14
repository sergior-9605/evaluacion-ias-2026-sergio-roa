import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';
import { DocumentType } from './claim.models';

/**
 * Mensajes de validación: copia LITERAL de
 * backend/.../domain/model/claim/ClaimMessages.java (fuente única en el servidor).
 * Si cambia uno allá, debe cambiar aquí; el test claim-validation.spec.ts fija los textos.
 */
export const CLAIM_MESSAGES = {
  COVERAGE_REQUIRED: 'El amparo es obligatorio.',
  OCCURRENCE_REQUIRED: 'La fecha y hora de ocurrencia es obligatoria.',
  OCCURRENCE_IN_FUTURE: 'La fecha y hora de ocurrencia no puede ser posterior al momento del registro.',
  LOSS_REQUIRED: 'El valor estimado de la pérdida es obligatorio.',
  LOSS_POSITIVE: 'El valor estimado de la pérdida debe ser mayor que cero.',
  LOSS_MAX: 'El valor estimado de la pérdida no puede superar 1.000.000.000.000.',
  DESCRIPTION_REQUIRED: 'La descripción es obligatoria.',
  DESCRIPTION_LENGTH: 'La descripción admite máximo 500 caracteres.',
  DOCUMENT_TYPE_REQUIRED: 'El tipo de documento es obligatorio.',
  DOCUMENT_NUMBER_REQUIRED: 'El número de documento es obligatorio.',
  DOCUMENT_CC: 'La cédula de ciudadanía debe tener entre 6 y 10 dígitos.',
  DOCUMENT_CE: 'La cédula de extranjería debe tener entre 6 y 10 dígitos.',
  DOCUMENT_NIT: 'El NIT debe tener 9 dígitos y el dígito de verificación.',
  DOCUMENT_PA: 'El pasaporte debe tener entre 6 y 9 caracteres alfanuméricos.',
  NAME_REQUIRED: 'El nombre del reportante es obligatorio.',
  NAME_LENGTH: 'El nombre del reportante admite máximo 120 caracteres.',
  PHONE_REQUIRED: 'El teléfono es obligatorio.',
  PHONE_FORMAT: 'El teléfono debe ser un celular colombiano de 10 dígitos que empiece por 3.',
  UNSAFE_TEXT: 'El texto contiene caracteres o patrones no permitidos.',
  POLICY_NUMBER_FORMAT: 'El número de póliza no tiene un formato válido.',
} as const;

export const LOSS_MAX = 1_000_000_000_000;
export const DESCRIPTION_MAX_LENGTH = 500;
export const NAME_MAX_LENGTH = 120;
export const PHONE_PATTERN = /^3\d{9}$/;
export const POLICY_NUMBER_PATTERN = /^[A-Z]{3}-\d{4}-\d{5}$/;
/** Hora de negocio: America/Bogota, UTC-5 sin horario de verano (§4.1). */
export const BUSINESS_OFFSET = '-05:00';

const DOCUMENT_RULES: Record<DocumentType, { pattern: RegExp; message: string }> = {
  CC: { pattern: /^\d{6,10}$/, message: CLAIM_MESSAGES.DOCUMENT_CC },
  CE: { pattern: /^\d{6,10}$/, message: CLAIM_MESSAGES.DOCUMENT_CE },
  NIT: { pattern: /^\d{9}-?\d$/, message: CLAIM_MESSAGES.DOCUMENT_NIT },
  PA: { pattern: /^[A-Za-z0-9]{6,9}$/, message: CLAIM_MESSAGES.DOCUMENT_PA },
};

/** Misma expresión que SafeTextValidator.java (NFKC + sin distinguir mayúsculas). */
const FORBIDDEN = /[<>]|javascript:|vbscript:|data:text\/html|\bon[a-z]+\s*=|&#|%3c|%3e/i;

export function isSafeText(value: string | null | undefined): boolean {
  return value == null || !FORBIDDEN.test(value.normalize('NFKC'));
}

/** Cada validador devuelve directamente el mensaje del servidor como valor del error. */
export function msg(message: string, when: (value: any) => boolean): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null =>
    when(control.value) ? { message } : null;
}

export const blank = (v: unknown) => v == null || String(v).trim() === '';

/** Aplica las reglas en orden y se queda con el PRIMER mensaje (como un único error por campo). */
export function rules(...validators: ValidatorFn[]): ValidatorFn {
  return (control) => {
    for (const validator of validators) {
      const error = validator(control);
      if (error) return error;
    }
    return null;
  };
}

export const required = (message: string) => msg(message, blank);
export const safeText = msg(CLAIM_MESSAGES.UNSAFE_TEXT, (v) => !isSafeText(v));
export const maxLength = (max: number, message: string) =>
  msg(message, (v) => typeof v === 'string' && v.trim().length > max);

/** Convierte el valor de <input type="datetime-local"> (2026-11-14T03:12) a OffsetDateTime en hora Colombia. */
export function toBusinessOffsetDateTime(local: string | null): string | null {
  if (!local) return null;
  const withSeconds = local.length === 16 ? `${local}:00` : local;
  return `${withSeconds}${BUSINESS_OFFSET}`;
}

export function occurrenceNotInFuture(now: () => Date = () => new Date()): ValidatorFn {
  return msg(CLAIM_MESSAGES.OCCURRENCE_IN_FUTURE, (v) => {
    const iso = toBusinessOffsetDateTime(v);
    return iso != null && new Date(iso).getTime() > now().getTime();
  });
}

/** Valida numeroDocumento según el tipoDocumento hermano (como ValidDocumentValidator.java). */
export const documentMatchesType: ValidatorFn = (control) => {
  const type = control.parent?.get('tipoDocumento')?.value as DocumentType | null;
  const value = control.value as string | null;
  if (!type || blank(value)) return null;
  const rule = DOCUMENT_RULES[type];
  return rule.pattern.test(value!) ? null : { message: rule.message };
};
