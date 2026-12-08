import { Route } from '@angular/router';
import { adminGuard, investidorGuard } from './core/guards';
import { routes } from './app.routes';

/** Garante que toda tela de admin e de investidor está atrás do guard certo (inclusive filhas). */
describe('Mapa de rotas', () => {
  const admin = routes.find((r) => r.path === 'admin') as Route;
  const investidor = routes.find(
    (r) => r.path === '' && r.data?.['area'] === 'investidor',
  ) as Route;

  it('área /admin protegida por adminGuard em canActivate e canActivateChild', () => {
    expect(admin.canActivate).toContain(adminGuard);
    expect(admin.canActivateChild).toContain(adminGuard);
    expect(admin.children?.map((c) => c.path)).toEqual([
      '',
      'usuarios',
      'corretoras',
      'acoes',
      'conta',
    ]);
  });

  it('área do investidor protegida por investidorGuard', () => {
    expect(investidor.canActivate).toContain(investidorGuard);
    expect(investidor.canActivateChild).toContain(investidorGuard);
    expect(investidor.children?.map((c) => c.path)).toContain('carteiras/:id');
  });

  it('todas as telas carregam sob demanda (lazy) e rota desconhecida volta à raiz', async () => {
    const filhas = [
      ...(admin.children ?? []),
      ...(investidor.children ?? []),
      ...routes.filter((r) => r.loadComponent),
    ];
    for (const r of filhas) {
      expect(typeof (await r.loadComponent!())).toBe('function');
    }
    expect(routes.at(-1)).toEqual({ path: '**', redirectTo: '' });
  });
});
