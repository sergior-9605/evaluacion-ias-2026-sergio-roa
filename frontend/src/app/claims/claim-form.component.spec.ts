import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ClaimFormComponent, PREVIEW_DEBOUNCE_MS } from './claim-form.component';
import { CLAIM_MESSAGES as M } from './claim-validation';
import { axeViolations } from './testing/axe';

const POLICY = 'HOG-2025-00315';
const URL = `/polizas/${POLICY}/reclamaciones`;

describe('ClaimFormComponent', () => {
  let fixture: ComponentFixture<ClaimFormComponent>;
  let component: ClaimFormComponent;
  let http: HttpTestingController;
  let el: HTMLElement;

  beforeEach(() => {
    vi.useFakeTimers({ shouldAdvanceTime: false });
    vi.setSystemTime(new Date('2026-11-19T10:00:00-05:00'));
    TestBed.configureTestingModule({
      imports: [ClaimFormComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(ClaimFormComponent);
    fixture.componentRef.setInput('policyNumber', POLICY);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    document.body.appendChild(el); // para que focus() y document.activeElement funcionen
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
    el.remove();
    vi.useRealTimers();
  });

  const render = () => fixture.detectChanges();
  const text = (selector: string) => el.querySelector(selector)?.textContent?.trim() ?? '';

  function fillPreviewFields(amparo = 'TERREMOTO', fecha = '2026-11-14T03:12', valor = 6_800_000) {
    component.form.patchValue({ amparo: amparo as never, fechaHoraOcurrencia: fecha, valorEstimadoPerdida: valor });
  }

  function fillAll() {
    fillPreviewFields();
    component.form.patchValue({
      descripcion: 'Grietas en muros tras el sismo',
      reportante: { tipoDocumento: 'CC', numeroDocumento: '1032451287', nombre: 'Ana Pérez', telefono: '3001234567' },
    });
  }

  function expectPreview(): TestRequest {
    return http.expectOne((r) => r.url === URL && r.method === 'POST' && r.params.get('simular') === 'true');
  }

  describe('validaciones del cliente (mismos mensajes que el servidor)', () => {
    it('debeMostrarMensajesYEnfocarElPrimerCampoCuandoSeGuardaVacio', () => {
      el.querySelector<HTMLButtonElement>('button[type=submit]')!.click();
      render();

      expect(text('#amparo-error')).toBe(M.COVERAGE_REQUIRED);
      expect(text('#fechaHoraOcurrencia-error')).toBe(M.OCCURRENCE_REQUIRED);
      expect(text('#valorEstimadoPerdida-error')).toBe(M.LOSS_REQUIRED);
      expect(text('#descripcion-error')).toBe(M.DESCRIPTION_REQUIRED);
      expect(text('#tipoDocumento-error')).toBe(M.DOCUMENT_TYPE_REQUIRED);
      expect(text('#telefono-error')).toBe(M.PHONE_REQUIRED);
      expect(document.activeElement?.id).toBe('amparo');
      const amparo = el.querySelector('#amparo')!;
      expect(amparo.getAttribute('aria-invalid')).toBe('true');
      expect(amparo.getAttribute('aria-describedby')).toBe('amparo-error');
    });

    it.each([
      ['CC', '123', M.DOCUMENT_CC],
      ['CE', '12345678901', M.DOCUMENT_CE],
      ['NIT', '90012345', M.DOCUMENT_NIT],
      ['PA', 'AB-123', M.DOCUMENT_PA],
    ])('debeValidarElNumeroSegunTipo %s', (tipo, numero, mensaje) => {
      const reporter = component.form.controls.reportante;
      reporter.patchValue({ tipoDocumento: tipo as never, numeroDocumento: numero });
      reporter.controls.numeroDocumento.markAsTouched();
      render();
      expect(text('#numeroDocumento-error')).toBe(mensaje);
    });

    it('debeAceptarNitConYSinGuion', () => {
      const reporter = component.form.controls.reportante;
      reporter.patchValue({ tipoDocumento: 'NIT', numeroDocumento: '900123456-7' });
      expect(reporter.controls.numeroDocumento.valid).toBe(true);
      reporter.patchValue({ numeroDocumento: '9001234567' });
      expect(reporter.controls.numeroDocumento.valid).toBe(true);
    });

    it('debeRevalidarElNumeroAlCambiarElTipo', () => {
      const reporter = component.form.controls.reportante;
      reporter.patchValue({ tipoDocumento: 'PA', numeroDocumento: 'AB12345' });
      expect(reporter.controls.numeroDocumento.valid).toBe(true);
      reporter.controls.tipoDocumento.setValue('CC');
      expect(reporter.controls.numeroDocumento.errors?.['message']).toBe(M.DOCUMENT_CC);
    });

    it('debeRechazarTelefonoQueNoEsCelularColombiano', () => {
      const phone = component.form.controls.reportante.controls.telefono;
      phone.setValue('6011234567');
      expect(phone.errors?.['message']).toBe(M.PHONE_FORMAT);
    });

    it('debeRechazarXssEnDescripcionYNombre', () => {
      component.form.controls.descripcion.setValue('<img src=x onerror=alert(1)>');
      component.form.controls.reportante.controls.nombre.setValue('javascript:alert(1)');
      expect(component.form.controls.descripcion.errors?.['message']).toBe(M.UNSAFE_TEXT);
      expect(component.form.controls.reportante.controls.nombre.errors?.['message']).toBe(M.UNSAFE_TEXT);
    });

    it('debeRechazarOcurrenciaFuturaYPerdidaNoPositiva', () => {
      fillPreviewFields('INCENDIO', '2026-11-19T10:01', 0);
      expect(component.form.controls.fechaHoraOcurrencia.errors?.['message']).toBe(M.OCCURRENCE_IN_FUTURE);
      expect(component.form.controls.valorEstimadoPerdida.errors?.['message']).toBe(M.LOSS_POSITIVE);
    });
  });

  describe('vista previa del deducible', () => {
    it('debeSimularConDebounceYMostrarDeducibleYNeto', () => {
      fillPreviewFields();
      vi.advanceTimersByTime(PREVIEW_DEBOUNCE_MS - 1);
      http.expectNone((r) => r.params.get('simular') === 'true');
      vi.advanceTimersByTime(1);

      const req = expectPreview();
      expect(req.request.headers.get('X-Asesor-Id')).toBeTruthy();
      expect(req.request.body).toEqual({
        amparo: 'TERREMOTO',
        fechaHoraOcurrencia: '2026-11-14T03:12:00-05:00',
        valorEstimadoPerdida: 6_800_000,
      });
      req.flush({ deducibleAplicado: 6_800_000, valorNetoEstimado: 0, versionCondiciones: 1, eventoSismicoInicio: null });
      render();

      const preview = text('[data-testid=preview]').replace(/\s/g, ' ');
      expect(preview).toContain('Deducible');
      expect(preview).toMatch(/6\.800\.000/);
      expect(preview).toContain('Valor neto estimado');
    });

    it('debeCancelarLaPeticionAnteriorCuandoCambiaElValor', () => {
      fillPreviewFields();
      vi.advanceTimersByTime(PREVIEW_DEBOUNCE_MS);
      const first = expectPreview();

      component.form.controls.valorEstimadoPerdida.setValue(4_500_000);
      vi.advanceTimersByTime(PREVIEW_DEBOUNCE_MS);
      const second = expectPreview();

      expect(first.cancelled).toBe(true);
      expect(second.request.body.valorEstimadoPerdida).toBe(4_500_000);
      second.flush({ deducibleAplicado: 800_000, valorNetoEstimado: 3_700_000, versionCondiciones: 1, eventoSismicoInicio: null });
    });

    it('noDebeSimularMientrasLosCamposDelCalculoSeanInvalidos', () => {
      component.form.controls.amparo.setValue('INCENDIO');
      vi.advanceTimersByTime(PREVIEW_DEBOUNCE_MS * 2);
      http.expectNone(URL);
    });

    it('debeMostrarElMotivoCuandoLaPolizaNoCubre422', () => {
      fillPreviewFields();
      vi.advanceTimersByTime(PREVIEW_DEBOUNCE_MS);
      expectPreview().flush(
        { status: 422, detail: 'La póliza no tiene contratado el amparo TERREMOTO.' },
        { status: 422, statusText: 'Unprocessable Entity' },
      );
      render();
      expect(text('[data-testid=preview]')).toBe('La póliza no tiene contratado el amparo TERREMOTO.');
    });
  });

  describe('registro', () => {
    function submitValidForm(): TestRequest {
      fillAll();
      vi.advanceTimersByTime(PREVIEW_DEBOUNCE_MS);
      expectPreview().flush({ deducibleAplicado: 6_800_000, valorNetoEstimado: 0, versionCondiciones: 3, eventoSismicoInicio: null });
      component.submit();
      return http.expectOne((r) => r.url === URL && r.method === 'POST' && !r.params.has('simular'));
    }

    it('debeEnviarVersionYNetoInformadoYLimpiarElFormularioAlRegistrar', () => {
      const registered = vi.fn();
      component.registered.subscribe(registered);
      const req = submitValidForm();

      expect(req.request.body.versionCondiciones).toBe(3);
      expect(req.request.body.valorNetoInformado).toBe(0);
      req.flush(
        { numeroReclamacion: 'R-2026-000123', estado: 'REGISTRADA', deducibleAplicado: 6_800_000, valorNetoEstimado: 0, versionCondiciones: 3, eventoSismicoInicio: null },
        { status: 201, statusText: 'Created' },
      );
      render();

      expect(text('[data-testid=success]')).toBe('Reclamación R-2026-000123 registrada.');
      expect(component.form.controls.reportante.controls.numeroDocumento.value).toBe('');
      expect(registered).toHaveBeenCalled();
    });

    it('debeMapearLosErrores400DelServidorACadaCampo', () => {
      submitValidForm().flush(
        { status: 400, errors: [{ field: 'reportante.telefono', message: M.PHONE_FORMAT }] },
        { status: 400, statusText: 'Bad Request' },
      );
      render();

      expect(text('#telefono-error')).toBe(M.PHONE_FORMAT);
      expect(el.querySelector('#telefono')!.getAttribute('aria-describedby')).toContain('telefono-error');
      expect(document.activeElement?.id).toBe('telefono');
    });

    it('debeMostrarMensajeClaroCuandoLaPolizaNoExiste404', () => {
      submitValidForm().flush(
        { status: 404, detail: 'La póliza HOG-2025-00315 no existe.' },
        { status: 404, statusText: 'Not Found' },
      );
      render();
      expect(text('[data-testid=submit-error]')).toBe('La póliza HOG-2025-00315 no existe.');
    });

    it('debePedirReinformarYRecalcularCuandoCambianLasCondiciones409', () => {
      submitValidForm().flush(
        { status: 409, detail: 'Las condiciones de deducible cambiaron.' },
        { status: 409, statusText: 'Conflict' },
      );
      render();
      expect(text('[data-testid=submit-error]')).toContain('Informe al asegurado el nuevo valor');
      expectPreview().flush({ deducibleAplicado: 7_000_000, valorNetoEstimado: 0, versionCondiciones: 4, eventoSismicoInicio: null });
    });
  });

  describe('accesibilidad', () => {
    it('noDebeTenerViolacionesAxeEnEstadoInicial', async () => {
      vi.useRealTimers();
      expect(await axeViolations(el, ['region'])).toEqual([]);
    });

    it('noDebeTenerViolacionesAxeConErroresVisibles', async () => {
      component.submit();
      render();
      vi.useRealTimers();
      expect(await axeViolations(el, ['region'])).toEqual([]);
    });
  });
});
