import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { Me, Papel, SessaoUsuario, TokenResponse } from './modelos';

const CHAVE = 'vertice.sessao';

/**
 * Sessão do usuário. O JWT fica no sessionStorage (some ao fechar a aba) e o papel exibido na
 * tela é só uma conveniência: quem decide o acesso é o servidor — os guards confirmam o papel
 * em /api/auth/me antes de abrir qualquer área, e a API devolve 403 para quem não pode.
 */
@Injectable({ providedIn: 'root' })
export class SessaoService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly estado = signal<SessaoUsuario | null>(this.ler());

  readonly usuario = this.estado.asReadonly();
  readonly autenticado = computed(() => this.estado() !== null);
  readonly ehAdmin = computed(() => this.estado()?.papel === 'ADMIN');
  readonly primeiroNome = computed(() => (this.estado()?.nome ?? '').split(' ')[0]);

  token(): string | null {
    const s = this.estado();
    if (!s) {
      return null;
    }
    if (s.expiraEmMs <= Date.now()) {
      this.limpar();
      return null;
    }
    return s.token;
  }

  login(email: string, senha: string): Observable<SessaoUsuario> {
    return this.http.post<TokenResponse>('/api/auth/login', { email, senha }).pipe(
      map((t) => ({
        token: t.token,
        expiraEmMs: Date.now() + t.expiraEm * 1000,
        papel: t.papel,
        nome: t.nome,
        email: email.trim().toLowerCase(),
      })),
      tap((s) => this.guardar(s)),
    );
  }

  cadastrar(nome: string, email: string, senha: string): Observable<unknown> {
    return this.http.post('/api/auth/cadastro', { nome, email, senha });
  }

  alterarSenha(senhaAtual: string, novaSenha: string): Observable<void> {
    return this.http.put<void>('/api/auth/senha', { senhaAtual, novaSenha });
  }

  /**
   * Pergunta ao servidor quem é o dono do token. Atualiza papel/nome locais (se alguém editou o
   * sessionStorage, vale o que o servidor disser) e devolve null se a sessão não é mais válida.
   */
  confirmarNoServidor(): Observable<Me | null> {
    if (!this.token()) {
      return of(null);
    }
    return this.http.get<Me>('/api/auth/me').pipe(
      tap((me) => {
        const atual = this.estado();
        if (atual) {
          this.guardar({ ...atual, papel: me.papel, nome: me.nome, email: me.email });
        }
      }),
      catchError(() => {
        this.limpar();
        return of(null);
      }),
    );
  }

  /** Rota inicial de cada papel. */
  inicioDe(papel: Papel | undefined | null): string {
    return papel === 'ADMIN' ? '/admin' : '/inicio';
  }

  sair(motivo?: 'expirada'): void {
    this.limpar();
    void this.router.navigate(['/login'], motivo ? { queryParams: { motivo } } : {});
  }

  limpar(): void {
    sessionStorage.removeItem(CHAVE);
    this.estado.set(null);
  }

  private guardar(s: SessaoUsuario): void {
    sessionStorage.setItem(CHAVE, JSON.stringify(s));
    this.estado.set(s);
  }

  private ler(): SessaoUsuario | null {
    try {
      const bruto = sessionStorage.getItem(CHAVE);
      if (!bruto) {
        return null;
      }
      const s = JSON.parse(bruto) as SessaoUsuario;
      return s && typeof s.token === 'string' && s.expiraEmMs > Date.now() ? s : null;
    } catch {
      return null;
    }
  }
}
