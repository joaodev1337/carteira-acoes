import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { SessaoService } from './sessao.service';

/**
 * Anexa o JWT só às chamadas da própria API (/api/...), nunca a outros domínios, e encerra a
 * sessão quando o servidor responde 401 (token expirado, usuário desativado, etc.).
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const sessao = inject(SessaoService);
  const ehApi = req.url.startsWith('/api/');
  const publica = req.url === '/api/auth/login' || req.url === '/api/auth/cadastro';
  const token = ehApi && !publica ? sessao.token() : null;
  const pedido = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(pedido).pipe(
    catchError((erro: unknown) => {
      if (erro instanceof HttpErrorResponse && erro.status === 401 && token) {
        sessao.sair('expirada');
      }
      return throwError(() => erro);
    }),
  );
};
