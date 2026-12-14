import { Component } from '@angular/core';
import { PolicyClaimsPageComponent } from './claims/policy-claims-page.component';

@Component({
  selector: 'app-root',
  imports: [PolicyClaimsPageComponent],
  template: `<a class="skip-link" href="#contenido">Saltar al contenido</a><app-policy-claims-page />`,
})
export class App {}
