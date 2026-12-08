import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

/** Converte qualquer erro (ProblemDetail da API, rede, etc.) numa frase para o usuário. */
export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof HttpErrorResponse) {
    if (erro.status === 0) {
      return 'Não foi possível falar com o servidor. Verifique se a API está no ar.';
    }
    const corpo = erro.error as
      { detail?: string; title?: string; campos?: Record<string, string> } | null | undefined;
    if (corpo?.campos && Object.keys(corpo.campos).length) {
      return Object.entries(corpo.campos)
        .map(([campo, msg]) => `${campo}: ${msg}`)
        .join(' · ');
    }
    if (corpo?.detail) {
      return corpo.detail;
    }
    if (erro.status === 403) {
      return 'Você não tem permissão para esta ação.';
    }
    return corpo?.title ?? `Erro ${erro.status}`;
  }
  return erro instanceof Error ? erro.message : 'Erro inesperado.';
}

/** Código de negócio que a API devolve em ProblemDetail.codigo (ex.: TICKER_DUPLICADO). */
export function codigoDeErro(erro: unknown): string | null {
  if (erro instanceof HttpErrorResponse) {
    return (erro.error as { codigo?: string } | null)?.codigo ?? null;
  }
  return null;
}

@Injectable({ providedIn: 'root' })
export class AvisosService {
  private readonly snack = inject(MatSnackBar);

  sucesso(mensagem: string): void {
    this.snack.open(mensagem, 'OK', { duration: 3500, panelClass: 'aviso-sucesso' });
  }

  alerta(mensagem: string): void {
    this.snack.open(mensagem, 'Entendi', { duration: 6000, panelClass: 'aviso-alerta' });
  }

  erro(erro: unknown): void {
    this.snack.open(mensagemDeErro(erro), 'Fechar', { duration: 7000, panelClass: 'aviso-erro' });
  }
}
