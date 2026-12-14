import axe from 'axe-core';

/**
 * Revisión automática de accesibilidad (WCAG 2.0/2.1/2.2 A y AA) con axe-core.
 * color-contrast se desactiva aquí porque jsdom no calcula estilos renderizados; el contraste se
 * revisa con axe en el navegador (extensión axe DevTools) sobre la app en ejecución.
 */
export async function axeViolations(element: Element, disabledRules: string[] = []): Promise<string[]> {
  const rules = Object.fromEntries(['color-contrast', ...disabledRules].map((id) => [id, { enabled: false }]));
  const result = await axe.run(element, {
    runOnly: { type: 'tag', values: ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa', 'best-practice'] },
    rules,
  });
  return result.violations.map((v) => `${v.id}: ${v.help} (${v.nodes.map((n) => n.target.join(' ')).join(', ')})`);
}
