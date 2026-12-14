import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Subject, catchError, map, of, switchMap, tap } from 'rxjs';
import { COVERAGE_LABELS, DOCUMENT_TYPE_LABELS, PolicyClaimsResponse } from './claim.models';
import { CLAIM_MESSAGES, POLICY_NUMBER_PATTERN } from './claim-validation';
import { ClaimFormComponent } from './claim-form.component';
import { ClaimsApiService, describeHttpError } from './claims-api.service';
import { BogotaDateTimePipe, CopPipe } from './format.pipes';

interface LoadRequest {
  policyNumber: string;
  page: number;
  size: number;
}

/**
 * Pantalla del asesor: busca la póliza, muestra su resumen y una página de reclamaciones (paginación
 * del servidor; nunca se cargan todas: COP-2024-00011 tiene 11.380) y el formulario de registro.
 * Sin auto-refresco: la tabla se recarga solo al buscar, paginar o registrar.
 */
@Component({
  selector: 'app-policy-claims-page',
  imports: [ReactiveFormsModule, ClaimFormComponent, CopPipe, BogotaDateTimePipe],
  templateUrl: './policy-claims-page.component.html',
})
export class PolicyClaimsPageComponent {
  private readonly api = inject(ClaimsApiService);
  private readonly loads = new Subject<LoadRequest>();
  private readonly searchInput = viewChild.required<ElementRef<HTMLInputElement>>('searchInput');

  readonly pageSizes = [10, 20, 50];
  readonly coverageLabels = COVERAGE_LABELS;
  readonly documentLabels = DOCUMENT_TYPE_LABELS;

  readonly search = new FormControl('', { nonNullable: true });
  readonly searchError = signal<string | null>(null);
  readonly data = signal<PolicyClaimsResponse | null>(null);
  readonly loading = signal(false);
  readonly loadError = signal<string | null>(null);
  readonly size = signal(20);

  constructor() {
    // switchMap: una búsqueda o página nueva cancela la petición anterior en curso.
    this.loads
      .pipe(
        tap(() => {
          this.loading.set(true);
          this.loadError.set(null);
        }),
        switchMap((req) =>
          this.api.getPolicyClaims(req.policyNumber, req.page, req.size).pipe(
            map((response) => ({ response, error: null as string | null })),
            catchError((e) => of({ response: null, error: describeHttpError(e) })),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ response, error }) => {
        this.loading.set(false);
        this.loadError.set(error);
        // Si falla un cambio de página se conserva lo mostrado (y lo que el asesor lleva en el formulario).
        if (response) this.data.set(response);
      });
  }

  coverageList(response: PolicyClaimsResponse): string {
    return response.poliza.amparos.map((a) => COVERAGE_LABELS[a]).join(', ');
  }

  onSearch(): void {
    const policyNumber = this.search.value.trim().toUpperCase();
    if (!POLICY_NUMBER_PATTERN.test(policyNumber)) {
      this.searchError.set(CLAIM_MESSAGES.POLICY_NUMBER_FORMAT);
      this.searchInput().nativeElement.focus();
      return;
    }
    this.searchError.set(null);
    this.search.setValue(policyNumber);
    this.data.set(null);
    this.loads.next({ policyNumber, page: 0, size: this.size() });
  }

  goToPage(page: number): void {
    const current = this.data();
    if (!current) return;
    this.loads.next({ policyNumber: current.poliza.numero, page, size: this.size() });
  }

  changeSize(value: string): void {
    this.size.set(Number(value));
    this.goToPage(0);
  }

  /** Tras registrar, se recarga la primera página (la más reciente). */
  onRegistered(): void {
    this.goToPage(0);
  }
}
