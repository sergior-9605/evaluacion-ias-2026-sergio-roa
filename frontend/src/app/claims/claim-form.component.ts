import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, ElementRef, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { catchError, debounceTime, distinctUntilChanged, map, of, startWith, switchMap } from 'rxjs';
import {
  COVERAGE_LABELS,
  Coverage,
  DOCUMENT_TYPE_LABELS,
  DeductiblePreviewResponse,
  DocumentType,
  ProblemDetail,
  RegisterClaimRequest,
  RegisteredClaimResponse,
} from './claim.models';
import {
  CLAIM_MESSAGES as M,
  DESCRIPTION_MAX_LENGTH,
  LOSS_MAX,
  NAME_MAX_LENGTH,
  PHONE_PATTERN,
  blank,
  documentMatchesType,
  maxLength,
  msg,
  occurrenceNotInFuture,
  required,
  rules,
  safeText,
  toBusinessOffsetDateTime,
} from './claim-validation';
import { ClaimsApiService, describeHttpError } from './claims-api.service';
import { CopPipe } from './format.pipes';

/** Orden visual de los campos: se usa para llevar el foco al primer error. */
const FIELDS: ReadonlyArray<{ path: string; id: string }> = [
  { path: 'amparo', id: 'amparo' },
  { path: 'fechaHoraOcurrencia', id: 'fechaHoraOcurrencia' },
  { path: 'valorEstimadoPerdida', id: 'valorEstimadoPerdida' },
  { path: 'descripcion', id: 'descripcion' },
  { path: 'reportante.tipoDocumento', id: 'tipoDocumento' },
  { path: 'reportante.numeroDocumento', id: 'numeroDocumento' },
  { path: 'reportante.nombre', id: 'nombre' },
  { path: 'reportante.telefono', id: 'telefono' },
];

export const PREVIEW_DEBOUNCE_MS = 400;

type PreviewState =
  | { kind: 'idle' }
  | { kind: 'loading' }
  | { kind: 'ok'; value: DeductiblePreviewResponse }
  | { kind: 'error'; message: string };

/**
 * Formulario de registro de reclamación. Mientras se diligencia muestra deducible y valor neto
 * (POST ?simular=true con debounce + switchMap, que cancela la petición anterior). Al guardar envía
 * versionCondiciones y valorNetoInformado: si cambiaron en el servidor responde 409.
 */
@Component({
  selector: 'app-claim-form',
  imports: [ReactiveFormsModule, CopPipe],
  templateUrl: './claim-form.component.html',
})
export class ClaimFormComponent {
  readonly policyNumber = input.required<string>();
  readonly registered = output<RegisteredClaimResponse>();

  private readonly api = inject(ClaimsApiService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly coverages = Object.entries(COVERAGE_LABELS) as [Coverage, string][];
  readonly documentTypes = Object.entries(DOCUMENT_TYPE_LABELS) as [DocumentType, string][];
  readonly descriptionMax = DESCRIPTION_MAX_LENGTH;

  readonly form = this.fb.group({
    amparo: this.fb.control<Coverage | null>(null, required(M.COVERAGE_REQUIRED)),
    fechaHoraOcurrencia: this.fb.control<string | null>(
      null,
      rules(required(M.OCCURRENCE_REQUIRED), occurrenceNotInFuture()),
    ),
    valorEstimadoPerdida: this.fb.control<number | null>(
      null,
      rules(
        required(M.LOSS_REQUIRED),
        msg(M.LOSS_POSITIVE, (v) => v != null && v <= 0),
        msg(M.LOSS_MAX, (v) => v != null && v > LOSS_MAX),
      ),
    ),
    descripcion: this.fb.control(
      '',
      rules(required(M.DESCRIPTION_REQUIRED), maxLength(DESCRIPTION_MAX_LENGTH, M.DESCRIPTION_LENGTH), safeText),
    ),
    reportante: this.fb.group({
      tipoDocumento: this.fb.control<DocumentType | null>(null, required(M.DOCUMENT_TYPE_REQUIRED)),
      numeroDocumento: this.fb.control('', rules(required(M.DOCUMENT_NUMBER_REQUIRED), safeText, documentMatchesType)),
      nombre: this.fb.control(
        '',
        rules(required(M.NAME_REQUIRED), maxLength(NAME_MAX_LENGTH, M.NAME_LENGTH), safeText),
      ),
      telefono: this.fb.control(
        '',
        rules(required(M.PHONE_REQUIRED), msg(M.PHONE_FORMAT, (v) => !blank(v) && !PHONE_PATTERN.test(v))),
      ),
    }),
  });

  readonly submitted = signal(false);
  readonly saving = signal(false);
  readonly preview = signal<PreviewState>({ kind: 'idle' });
  readonly submitError = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  /** Máximo del selector de fecha: ahora en hora de Colombia. */
  readonly maxOccurrence = new Date(Date.now() - 5 * 3600_000).toISOString().slice(0, 16);

  constructor() {
    const reporter = this.form.controls.reportante.controls;
    reporter.tipoDocumento.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe(() => reporter.numeroDocumento.updateValueAndValidity());
    this.watchPreview(inject(DestroyRef));
  }

  /** Vista previa: solo cuando los 3 campos que afectan el cálculo son válidos. */
  private watchPreview(destroyRef: DestroyRef): void {
    const c = this.form.controls;
    this.form.valueChanges
      .pipe(
        startWith(null),
        map(() => ({
          valid: c.amparo.valid && c.fechaHoraOcurrencia.valid && c.valorEstimadoPerdida.valid,
          body: {
            amparo: c.amparo.value,
            fechaHoraOcurrencia: toBusinessOffsetDateTime(c.fechaHoraOcurrencia.value),
            valorEstimadoPerdida: c.valorEstimadoPerdida.value,
          } satisfies RegisterClaimRequest,
        })),
        debounceTime(PREVIEW_DEBOUNCE_MS),
        distinctUntilChanged((a, b) => a.valid === b.valid && JSON.stringify(a.body) === JSON.stringify(b.body)),
        switchMap(({ valid, body }) => {
          if (!valid) return of<PreviewState>({ kind: 'idle' });
          this.preview.set({ kind: 'loading' });
          return this.api.preview(this.policyNumber(), body).pipe(
            map((value): PreviewState => ({ kind: 'ok', value })),
            catchError((error) => of<PreviewState>({ kind: 'error', message: describeHttpError(error) })),
          );
        }),
        takeUntilDestroyed(destroyRef),
      )
      .subscribe((state) => this.preview.set(state));
  }

  /** Mensaje del primer error del campo, visible tras tocarlo o al intentar guardar. */
  errorOf(path: string): string | null {
    const control = this.form.get(path);
    if (!control || control.valid || !(control.touched || this.submitted())) return null;
    return (control.errors?.['message'] as string | undefined) ?? null;
  }

  describedBy(path: string, id: string, hint?: string): string | null {
    const ids = [hint, this.errorOf(path) ? `${id}-error` : null].filter(Boolean);
    return ids.length ? ids.join(' ') : null;
  }

  submit(): void {
    this.submitted.set(true);
    this.submitError.set(null);
    this.success.set(null);
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      this.focusFirstInvalid();
      return;
    }
    const current = this.preview();
    const value = this.form.getRawValue();
    const body: RegisterClaimRequest = {
      ...value,
      fechaHoraOcurrencia: toBusinessOffsetDateTime(value.fechaHoraOcurrencia),
      descripcion: value.descripcion.trim(),
      reportante: { ...value.reportante, nombre: value.reportante.nombre.trim() },
      ...(current.kind === 'ok'
        ? {
            versionCondiciones: current.value.versionCondiciones,
            valorNetoInformado: current.value.valorNetoEstimado,
          }
        : {}),
    };
    this.saving.set(true);
    this.api.register(this.policyNumber(), body).subscribe({
      next: (response) => {
        this.saving.set(false);
        const claim = response.body!;
        this.success.set(
          response.status === 201
            ? `Reclamación ${claim.numeroReclamacion} registrada.`
            : `Este daño ya estaba registrado como la reclamación ${claim.numeroReclamacion}; no se creó otra.`,
        );
        // Se limpian los datos personales del formulario apenas se registran.
        this.form.reset();
        this.submitted.set(false);
        this.registered.emit(claim);
      },
      error: (error) => {
        this.saving.set(false);
        this.handleSubmitError(error);
      },
    });
  }

  private handleSubmitError(error: unknown): void {
    if (error instanceof HttpErrorResponse && error.status === 400) {
      const problem = error.error as ProblemDetail | null;
      const unmapped: string[] = [];
      for (const fieldError of problem?.errors ?? []) {
        const control = this.form.get(fieldError.field);
        if (control) {
          control.setErrors({ message: fieldError.message });
          control.markAsTouched();
        } else {
          unmapped.push(fieldError.message);
        }
      }
      this.submitError.set(unmapped.length ? unmapped.join(' ') : 'Revise los campos marcados.');
      this.focusFirstInvalid();
      return;
    }
    if (error instanceof HttpErrorResponse && error.status === 409) {
      this.submitError.set(`${describeHttpError(error)} Informe al asegurado el nuevo valor y guarde de nuevo.`);
      this.refreshPreview();
      return;
    }
    this.submitError.set(describeHttpError(error));
  }

  private refreshPreview(): void {
    const c = this.form.controls;
    this.preview.set({ kind: 'loading' });
    this.api
      .preview(this.policyNumber(), {
        amparo: c.amparo.value,
        fechaHoraOcurrencia: toBusinessOffsetDateTime(c.fechaHoraOcurrencia.value),
        valorEstimadoPerdida: c.valorEstimadoPerdida.value,
      })
      .subscribe({
        next: (value) => this.preview.set({ kind: 'ok', value }),
        error: (e) => this.preview.set({ kind: 'error', message: describeHttpError(e) }),
      });
  }

  private focusFirstInvalid(): void {
    const first = FIELDS.find((f) => this.form.get(f.path)?.invalid);
    if (first) {
      this.host.nativeElement.querySelector<HTMLElement>(`#${first.id}`)?.focus();
    }
  }
}
