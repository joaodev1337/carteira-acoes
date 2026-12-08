import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import axe from 'axe-core';
import { SessaoService } from './core/sessao.service';
import { LoginPagina } from './paginas/publico/login';
import { CadastroPagina } from './paginas/publico/cadastro';

/** Acessibilidade automática (axe-core) nas telas públicas. Contraste fica de fora: jsdom não calcula cor. */
describe('Acessibilidade (axe-core)', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: SessaoService, useValue: {} }],
    });
  });

  for (const [nome, tela] of [
    ['login', LoginPagina],
    ['cadastro', CadastroPagina],
  ] as const) {
    it(`tela de ${nome} sem violações graves`, async () => {
      const f = TestBed.createComponent(tela as typeof LoginPagina);
      await f.whenStable();
      document.body.appendChild(f.nativeElement);
      const r = await axe.run(f.nativeElement, {
        rules: { 'color-contrast': { enabled: false }, region: { enabled: false } },
      });
      const graves = r.violations.filter((v) => v.impact === 'critical' || v.impact === 'serious');
      expect(graves.map((v) => `${v.id}: ${v.help}`)).toEqual([]);
    });
  }
});
