import { Pipe, PipeTransform } from '@angular/core';

const COP = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
const DATE_TIME = new Intl.DateTimeFormat('es-CO', {
  timeZone: 'America/Bogota',
  dateStyle: 'medium',
  timeStyle: 'short',
});

/** Pesos colombianos sin decimales. */
@Pipe({ name: 'cop' })
export class CopPipe implements PipeTransform {
  transform(value: number | null | undefined): string {
    return value == null ? '' : COP.format(value);
  }
}

/** Fecha y hora en hora de negocio (America/Bogota), sin importar la zona del navegador. */
@Pipe({ name: 'bogotaDateTime' })
export class BogotaDateTimePipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    return value ? DATE_TIME.format(new Date(value)) : '';
  }
}
