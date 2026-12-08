import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Observable, map, of } from 'rxjs';
import { AvisosService } from './avisos.service';
import { Papel } from './modelos';
import { SessaoService } from './sessao.service';

export const AVISO_AREA_ADMIN =
  'Área restrita ao administrador. Você foi levado de volta ao seu painel de investidor.';

/**
 * Guard de área. Ordem das decisões:
 *  1. sem sessão → /login?returnUrl=<url pedida>;
 *  2. papel confirmado NO SERVIDOR (/api/auth/me) — editar o sessionStorage não dá acesso;
 *  3. papel errado → volta para a tela inicial do próprio papel.
 *     Ex.: investidor colou a URL /admin/usuarios → vai para /inicio com um aviso.
 */
export function areaGuard(papelExigido: Papel): CanActivateFn {
  return (_rota, estado): Observable<boolean | UrlTree> => {
    const sessao = inject(SessaoService);
    const router = inject(Router);
    const avisos = inject(AvisosService);
    const paraLogin = () =>
      router.createUrlTree(['/login'], { queryParams: { returnUrl: estado.url } });

    if (!sessao.token()) {
      return of(paraLogin());
    }
    return sessao.confirmarNoServidor().pipe(
      map((me) => {
        if (!me) {
          return paraLogin();
        }
        if (me.papel === papelExigido) {
          return true;
        }
        if (papelExigido === 'ADMIN') {
          avisos.alerta(AVISO_AREA_ADMIN);
        }
        return router.parseUrl(sessao.inicioDe(me.papel));
      }),
    );
  };
}

export const adminGuard = areaGuard('ADMIN');
export const investidorGuard = areaGuard('USER');

/** Login/cadastro só para quem não está logado; quem já está vai para a sua área. */
export const visitanteGuard: CanActivateFn = () => {
  const sessao = inject(SessaoService);
  const router = inject(Router);
  return sessao.token() ? router.parseUrl(sessao.inicioDe(sessao.usuario()?.papel)) : true;
};

/** Rota raiz: manda cada um para a sua área (ou para o login). */
export const raizGuard: CanActivateFn = () => {
  const sessao = inject(SessaoService);
  const router = inject(Router);
  return router.parseUrl(sessao.token() ? sessao.inicioDe(sessao.usuario()?.papel) : '/login');
};
