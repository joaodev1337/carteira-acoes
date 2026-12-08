import { Routes } from '@angular/router';
import { adminGuard, investidorGuard, raizGuard, visitanteGuard } from './core/guards';
import { Shell } from './layout/shell';

/**
 * Mapa de rotas. As áreas são separadas por guard:
 *  - /admin/**  → adminGuard (canActivate + canActivateChild): investidor que colar uma URL de
 *                 admin é devolvido para /inicio com aviso;
 *  - demais     → investidorGuard: admin é levado para /admin.
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [raizGuard], children: [] },
  {
    path: 'login',
    canActivate: [visitanteGuard],
    title: 'Entrar · Vértice Invest',
    loadComponent: () => import('./paginas/publico/login').then((m) => m.LoginPagina),
  },
  {
    path: 'cadastro',
    canActivate: [visitanteGuard],
    title: 'Criar conta · Vértice Invest',
    loadComponent: () => import('./paginas/publico/cadastro').then((m) => m.CadastroPagina),
  },
  {
    path: 'admin',
    component: Shell,
    data: { area: 'admin' },
    canActivate: [adminGuard],
    canActivateChild: [adminGuard],
    children: [
      {
        path: '',
        title: 'Painel · Administração',
        loadComponent: () => import('./paginas/admin/painel').then((m) => m.PainelAdminPagina),
      },
      {
        path: 'usuarios',
        title: 'Usuários · Administração',
        loadComponent: () => import('./paginas/admin/usuarios').then((m) => m.UsuariosAdminPagina),
      },
      {
        path: 'corretoras',
        title: 'Corretoras · Administração',
        loadComponent: () =>
          import('./paginas/admin/corretoras').then((m) => m.CorretorasAdminPagina),
      },
      {
        path: 'acoes',
        title: 'Catálogo de ações · Administração',
        loadComponent: () => import('./paginas/admin/acoes-admin').then((m) => m.AcoesAdminPagina),
      },
      {
        path: 'conta',
        title: 'Minha conta · Administração',
        loadComponent: () => import('./paginas/comum/conta').then((m) => m.ContaPagina),
      },
    ],
  },
  {
    path: '',
    component: Shell,
    data: { area: 'investidor' },
    canActivate: [investidorGuard],
    canActivateChild: [investidorGuard],
    children: [
      {
        path: 'inicio',
        title: 'Visão geral · Vértice Invest',
        loadComponent: () => import('./paginas/investidor/inicio').then((m) => m.InicioPagina),
      },
      {
        path: 'carteiras',
        title: 'Carteiras · Vértice Invest',
        loadComponent: () =>
          import('./paginas/investidor/carteiras').then((m) => m.CarteirasPagina),
      },
      {
        path: 'carteiras/:id',
        title: 'Carteira · Vértice Invest',
        loadComponent: () =>
          import('./paginas/investidor/carteira-detalhe').then((m) => m.CarteiraDetalhePagina),
      },
      {
        path: 'operacoes',
        title: 'Operações · Vértice Invest',
        loadComponent: () =>
          import('./paginas/investidor/operacoes').then((m) => m.OperacoesPagina),
      },
      {
        path: 'acoes',
        title: 'Ações · Vértice Invest',
        loadComponent: () => import('./paginas/investidor/acoes').then((m) => m.AcoesPagina),
      },
      {
        path: 'acoes/:id',
        title: 'Ação · Vértice Invest',
        loadComponent: () =>
          import('./paginas/investidor/acao-detalhe').then((m) => m.AcaoDetalhePagina),
      },
      {
        path: 'conta',
        title: 'Minha conta · Vértice Invest',
        loadComponent: () => import('./paginas/comum/conta').then((m) => m.ContaPagina),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
