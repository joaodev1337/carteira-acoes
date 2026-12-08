import { Component, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { Router, RouterLink } from '@angular/router';
import { mensagemDeErro } from '../../core/avisos.service';
import { SessaoService } from '../../core/sessao.service';
import { Vitrine } from './vitrine';

/** Aceita só caminhos internos no returnUrl (evita redirecionamento aberto para outro site). */
export function destinoSeguro(url: string | undefined | null): string | null {
  if (!url || !url.startsWith('/') || url.startsWith('//') || url.startsWith('/login')) {
    return null;
  }
  return url;
}

@Component({
  selector: 'app-login',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    Vitrine,
  ],
  styleUrl: './acesso.scss',
  template: `
    <app-vitrine />
    <section class="painel">
      <form class="formulario-acesso" [formGroup]="form" (ngSubmit)="entrar()">
        <h1>Bem-vindo de volta</h1>
        <p>Entre para acompanhar suas carteiras.</p>

        @if (motivo() === 'expirada') {
          <div class="alerta" role="alert">
            <mat-icon>schedule</mat-icon> Sua sessão expirou. Entre novamente.
          </div>
        }
        @if (erro()) {
          <div class="alerta" role="alert"><mat-icon>error_outline</mat-icon> {{ erro() }}</div>
        }

        <mat-form-field>
          <mat-label>E-mail</mat-label>
          <input matInput type="email" formControlName="email" autocomplete="username" />
          <mat-icon matPrefix>alternate_email</mat-icon>
          @if (form.controls.email.hasError('email')) {
            <mat-error>Informe um e-mail válido</mat-error>
          }
        </mat-form-field>

        <mat-form-field>
          <mat-label>Senha</mat-label>
          <input
            matInput
            [type]="mostrarSenha() ? 'text' : 'password'"
            formControlName="senha"
            autocomplete="current-password"
          />
          <mat-icon matPrefix>lock</mat-icon>
          <button
            mat-icon-button
            matSuffix
            type="button"
            (click)="mostrarSenha.set(!mostrarSenha())"
            [attr.aria-label]="mostrarSenha() ? 'Ocultar senha' : 'Mostrar senha'"
          >
            <mat-icon>{{ mostrarSenha() ? 'visibility_off' : 'visibility' }}</mat-icon>
          </button>
        </mat-form-field>

        <button mat-flat-button type="submit" [disabled]="form.invalid || enviando()">
          @if (enviando()) {
            <mat-spinner diameter="20" />
          } @else {
            Entrar
          }
        </button>

        <p class="alternativa">Ainda não tem conta? <a routerLink="/cadastro">Criar conta</a></p>

        <div class="demo">
          <strong>Ambiente de demonstração</strong><br />
          Investidor: <code>investidor&#64;vertice.local</code> / <code>Investidor&#64;2026</code
          ><br />
          Admin: <code>admin&#64;vertice.local</code> / <code>Admin&#64;2026</code>
        </div>
      </form>
    </section>
  `,
})
export class LoginPagina {
  private readonly sessao = inject(SessaoService);
  private readonly router = inject(Router);

  /** Query params ligados por withComponentInputBinding(). */
  readonly returnUrl = input<string>();
  readonly motivo = input<string>();

  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  protected readonly mostrarSenha = signal(false);

  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    senha: ['', Validators.required],
  });

  protected entrar(): void {
    if (this.form.invalid) {
      return;
    }
    this.enviando.set(true);
    this.erro.set(null);
    const { email, senha } = this.form.getRawValue();
    this.sessao.login(email, senha).subscribe({
      next: (s) => {
        this.enviando.set(false);
        // O returnUrl é só uma sugestão: os guards da rota de destino decidem se o papel pode
        // entrar (investidor com returnUrl de admin acaba em /inicio).
        void this.router.navigateByUrl(
          destinoSeguro(this.returnUrl()) ?? this.sessao.inicioDe(s.papel),
        );
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(e));
      },
    });
  }
}
