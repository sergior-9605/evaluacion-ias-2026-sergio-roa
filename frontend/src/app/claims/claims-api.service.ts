import { HttpClient, HttpErrorResponse, HttpHeaders, HttpParams, HttpResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, retry, throwError, timeout, timer } from 'rxjs';
import {
  DeductiblePreviewResponse,
  PolicyClaimsResponse,
  RegisterClaimRequest,
  RegisteredClaimResponse,
} from './claim.models';

/** Asesor simulado (el backend lo exige en X-Asesor-Id). Integración real: token OAuth2/JWT. */
export const ADVISOR_ID = 'asesor-demo';

/** Timeouts por debajo del p95 objetivo x varias veces; el usuario no espera indefinidamente. */
const GET_TIMEOUT_MS = 8_000;
const PREVIEW_TIMEOUT_MS = 5_000;
const POST_TIMEOUT_MS = 10_000;

/** Reintenta solo fallos transitorios (red, 502/503/504) con backoff exponencial: 500 ms, 1 s. */
function retryWithBackoff<T>(count = 2) {
  return retry<T>({
    count,
    delay: (error, attempt) => {
      const transient =
        error instanceof HttpErrorResponse && [0, 502, 503, 504].includes(error.status);
      return transient ? timer(500 * 2 ** (attempt - 1)) : throwError(() => error);
    },
  });
}

@Injectable({ providedIn: 'root' })
export class ClaimsApiService {
  private readonly http = inject(HttpClient);
  private readonly headers = new HttpHeaders({ 'X-Asesor-Id': ADVISOR_ID });

  private url(policyNumber: string): string {
    return `/polizas/${encodeURIComponent(policyNumber)}/reclamaciones`;
  }

  getPolicyClaims(policyNumber: string, page: number, size: number): Observable<PolicyClaimsResponse> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http
      .get<PolicyClaimsResponse>(this.url(policyNumber), { params })
      .pipe(timeout(GET_TIMEOUT_MS), retryWithBackoff());
  }

  /** POST ?simular=true: no persiste; es idempotente, así que admite reintento. */
  preview(policyNumber: string, body: RegisterClaimRequest): Observable<DeductiblePreviewResponse> {
    const params = new HttpParams().set('simular', true);
    return this.http
      .post<DeductiblePreviewResponse>(this.url(policyNumber), body, { params, headers: this.headers })
      .pipe(timeout(PREVIEW_TIMEOUT_MS), retryWithBackoff(1));
  }

  /** Registro real: SIN reintento automático (lo decide el asesor; el backend es idempotente por duplicado). */
  register(policyNumber: string, body: RegisterClaimRequest): Observable<HttpResponse<RegisteredClaimResponse>> {
    return this.http
      .post<RegisteredClaimResponse>(this.url(policyNumber), body, {
        headers: this.headers,
        observe: 'response',
      })
      .pipe(timeout(POST_TIMEOUT_MS));
  }
}

/** Mensaje claro para el asesor según el error HTTP (sin reflejar datos enviados). */
export function describeHttpError(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const detail = (error.error as { detail?: string } | null)?.detail;
    switch (error.status) {
      case 0:
        return 'No fue posible conectar con el servidor. Verifique la conexión e intente de nuevo.';
      case 404:
        return detail ?? 'La póliza no existe.';
      case 409:
      case 422:
        return detail ?? 'La solicitud no cumple una regla de negocio.';
      case 400:
        return detail ?? 'La solicitud tiene datos inválidos.';
    }
    return 'Ocurrió un error inesperado. Intente de nuevo en unos minutos.';
  }
  if (error instanceof Error && error.name === 'TimeoutError') {
    return 'El servidor tardó demasiado en responder. Intente de nuevo.';
  }
  return 'Ocurrió un error inesperado. Intente de nuevo en unos minutos.';
}
