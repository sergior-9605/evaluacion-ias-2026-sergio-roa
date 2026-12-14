import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { PolicyClaimsResponse } from './claim.models';
import { CLAIM_MESSAGES } from './claim-validation';
import { PolicyClaimsPageComponent } from './policy-claims-page.component';
import { axeViolations } from './testing/axe';

const RESPONSE: PolicyClaimsResponse = {
  poliza: {
    numero: 'COP-2024-00011',
    tipo: 'COPROPIEDAD',
    inmueble: 'Conjunto Los Robles',
    ciudad: 'Bogotá',
    valorAseguradoInmueble: 9_000_000_000,
    amparos: ['INCENDIO', 'TERREMOTO'],
    inicioVigencia: '2026-01-01',
    finVigencia: '2026-12-31',
  },
  reclamaciones: {
    contenido: [
      {
        numero: 'R-2026-000001',
        amparo: 'TERREMOTO',
        fechaHoraOcurrencia: '2026-11-14T03:12:00-05:00',
        valorEstimadoPerdida: 6_800_000,
        deducibleAplicado: 6_800_000,
        valorNetoEstimado: 0,
        estado: 'REGISTRADA',
        reportante: { tipoDocumento: 'CC', numeroDocumento: '******1287', nombre: 'Ana Pérez', telefono: '******4567' },
      },
    ],
    pagina: 0,
    tamano: 20,
    totalElementos: 11_380,
    totalPaginas: 569,
  },
};

describe('PolicyClaimsPageComponent', () => {
  let fixture: ComponentFixture<PolicyClaimsPageComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [PolicyClaimsPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(PolicyClaimsPageComponent);
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  function search(value: string) {
    fixture.componentInstance.search.setValue(value);
    fixture.componentInstance.onSearch();
    fixture.detectChanges();
  }

  it('debeRechazarNumeroDePolizaConFormatoInvalidoSinLlamarAlServidor', () => {
    search('abc');
    expect(el.querySelector('#numeroPoliza-error')?.textContent?.trim()).toBe(CLAIM_MESSAGES.POLICY_NUMBER_FORMAT);
    http.expectNone(() => true);
  });

  it('debePedirSoloUnaPaginaYMostrarDatosEnmascarados', () => {
    search('cop-2024-00011');
    const req = http.expectOne((r) => r.url === '/polizas/COP-2024-00011/reclamaciones');
    expect(req.request.params.get('page')).toBe('0');
    expect(req.request.params.get('size')).toBe('20');
    req.flush(RESPONSE);
    fixture.detectChanges();

    expect(el.querySelector('caption')?.textContent).toContain('11380');
    expect(el.querySelectorAll('tbody tr').length).toBe(1);
    expect(el.querySelector('tbody')?.textContent).toContain('******1287');
    expect(el.querySelector('tbody')?.textContent).toContain('******4567');
    expect(el.textContent).toContain('Página 1 de 569');
  });

  it('debePedirLaSiguientePaginaAlServidor', () => {
    search('COP-2024-00011');
    http.expectOne(() => true).flush(RESPONSE);
    fixture.detectChanges();

    const next = [...el.querySelectorAll('button')].find((b) => b.textContent?.includes('Siguiente'))!;
    next.click();
    expect(http.expectOne(() => true).request.params.get('page')).toBe('1');
  });

  it('debeMostrarMensajeClaroCuandoLaPolizaNoExiste', () => {
    search('HOG-2025-99999');
    http.expectOne(() => true).flush(
      { status: 404, detail: 'La póliza HOG-2025-99999 no existe.' },
      { status: 404, statusText: 'Not Found' },
    );
    fixture.detectChanges();
    expect(el.querySelector('[role=alert]')?.textContent?.trim()).toBe('La póliza HOG-2025-99999 no existe.');
  });

  it('noDebeTenerViolacionesAxeConLaPolizaCargada', async () => {
    search('COP-2024-00011');
    http.expectOne(() => true).flush(RESPONSE);
    fixture.detectChanges();
    await fixture.whenStable();
    expect(await axeViolations(el)).toEqual([]);
  });

  it('noDebeUsarAlmacenamientoDelNavegador', () => {
    const local = vi.spyOn(Storage.prototype, 'setItem');
    search('COP-2024-00011');
    http.expectOne(() => true).flush(RESPONSE);
    fixture.detectChanges();
    expect(local).not.toHaveBeenCalled();
  });
});
