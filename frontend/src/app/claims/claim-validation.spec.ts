import { CLAIM_MESSAGES, isSafeText, toBusinessOffsetDateTime } from './claim-validation';

describe('claim-validation', () => {
  it('debe usar los mismos textos que ClaimMessages.java del servidor', () => {
    expect(CLAIM_MESSAGES.DOCUMENT_NIT).toBe('El NIT debe tener 9 dígitos y el dígito de verificación.');
    expect(CLAIM_MESSAGES.PHONE_FORMAT).toBe(
      'El teléfono debe ser un celular colombiano de 10 dígitos que empiece por 3.',
    );
    expect(CLAIM_MESSAGES.UNSAFE_TEXT).toBe('El texto contiene caracteres o patrones no permitidos.');
  });

  it.each(['Se rompió el tubo del baño; agua en la sala (2° piso).', 'Ñandú, acción, ¿qué?', ''])(
    'debe aceptar texto normal: %s',
    (text) => expect(isSafeText(text)).toBe(true),
  );

  it.each([
    '<script>alert(1)</script>',
    '＜img src=x＞',
    'JavaScript:alert(1)',
    'x onerror = alert(1)',
    '&#60;b',
    '%3Cscript',
    'data:text/html,hola',
  ])('debe rechazar el vector XSS %s', (text) => expect(isSafeText(text)).toBe(false));

  it('debe convertir la fecha local del input a hora de Colombia con desfase', () => {
    expect(toBusinessOffsetDateTime('2026-11-14T03:12')).toBe('2026-11-14T03:12:00-05:00');
    expect(toBusinessOffsetDateTime(null)).toBeNull();
  });
});
