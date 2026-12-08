import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { vi } from 'vitest';
import { sessaoSalva } from '../../testing/apoio';
import { AvisosService } from './avisos.service';
import { AVISO_AREA_ADMIN, adminGuard, investidorGuard, raizGuard, visitanteGuard } from './guards';

@Component({ template: 'tela' })
class Tela {}

/**
 * Cenário cobrado na avaliação: o admin copia a URL de uma tela de admin e o investidor a cola
 * no navegador. O investidor tem de voltar para a tela dele, nunca ver a área de admin.
 */
describe('Guards de área (segurança admin × investidor)', () => {
  let http: HttpTestingController;
  let avisos: { alerta: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    sessionStorage.clear();
    avisos = { alerta: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AvisosService, useValue: avisos },
        provideRouter([
          { path: '', pathMatch: 'full', canActivate: [raizGuard], children: [] },
          { path: 'login', component: Tela, canActivate: [visitanteGuard] },
          {
            path: 'admin',
            canActivate: [adminGuard],
            canActivateChild: [adminGuard],
            children: [
              { path: '', component: Tela },
              { path: 'usuarios', component: Tela },
            ],
          },
          {
            path: '',
            canActivate: [investidorGuard],
            children: [{ path: 'inicio', component: Tela }],
          },
        ]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  /**
   * Navega e, a cada consulta que um guard fizer a /api/auth/me, responde com o papel dado
   * (ou 401). Devolve a URL final.
   */
  async function navegar(url: string, papel?: 'ADMIN' | 'USER' | 401): Promise<string> {
    const harness = await RouterTestingHarness.create();
    let terminou = false;
    const nav = harness.navigateByUrl(url).finally(() => (terminou = true));
    while (!terminou) {
      await new Promise((r) => setTimeout(r, 5));
      for (const req of http.match('/api/auth/me')) {
        if (papel === 401 || papel === undefined) {
          req.flush(null, { status: 401, statusText: 'Unauthorized' });
        } else {
          req.flush({ id: papel === 'ADMIN' ? 1 : 2, nome: 'X', email: 'x@vertice.local', papel });
        }
      }
    }
    await nav;
    http.verify();
    return TestBed.inject(Router).url;
  }

  it('INVESTIDOR que cola a URL /admin/usuarios volta para /inicio com aviso', async () => {
    sessaoSalva('USER');
    expect(await navegar('/admin/usuarios', 'USER')).toBe('/inicio');
    expect(avisos.alerta).toHaveBeenCalledWith(AVISO_AREA_ADMIN);
  });

  it('o papel vale o que o SERVIDOR disser, mesmo com sessionStorage adulterado para ADMIN', async () => {
    sessaoSalva('ADMIN'); // alguém editou o storage...
    expect(await navegar('/admin', 'USER')).toBe('/inicio'); // ...mas o token é de investidor
  });

  it('ADMIN acessa a área administrativa', async () => {
    sessaoSalva('ADMIN');
    expect(await navegar('/admin/usuarios', 'ADMIN')).toBe('/admin/usuarios');
    expect(avisos.alerta).not.toHaveBeenCalled();
  });

  it('ADMIN em rota de investidor é levado ao painel admin', async () => {
    sessaoSalva('ADMIN');
    expect(await navegar('/inicio', 'ADMIN')).toBe('/admin');
    expect(avisos.alerta).not.toHaveBeenCalled();
  });

  it('INVESTIDOR acessa a própria área', async () => {
    sessaoSalva('USER');
    expect(await navegar('/inicio', 'USER')).toBe('/inicio');
  });

  it('sem login vai para /login guardando a URL pedida', async () => {
    expect(await navegar('/admin/usuarios')).toBe('/login?returnUrl=%2Fadmin%2Fusuarios');
  });

  it('token recusado pelo servidor (401) derruba a sessão e manda ao login', async () => {
    sessaoSalva('USER');
    expect(await navegar('/inicio', 401)).toBe('/login?returnUrl=%2Finicio');
    expect(sessionStorage.getItem('vertice.sessao')).toBeNull();
  });

  it('sessão expirada é descartada sem nem consultar o servidor', async () => {
    sessaoSalva('USER', { expiraEmMs: Date.now() - 1000 });
    expect(await navegar('/admin')).toBe('/login?returnUrl=%2Fadmin');
  });

  it('logado não vê a tela de login: vai para a sua área', async () => {
    sessaoSalva('USER');
    expect(await navegar('/login', 'USER')).toBe('/inicio');
  });

  it('raiz sem sessão vai para o login', async () => {
    expect(await navegar('/')).toBe('/login');
  });

  it('raiz com sessão de admin vai para /admin', async () => {
    sessaoSalva('ADMIN');
    expect(await navegar('/', 'ADMIN')).toBe('/admin');
  });
});
