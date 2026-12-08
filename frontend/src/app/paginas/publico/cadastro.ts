import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { AvisosService, mensagemDeErro } from '../../core/avisos.service';
import { SessaoService } from '../../core/sessao.service';
import { Vitrine } from './vitrine';

/** Mesma política de senha do backend (PoliticaSenha.java). */
export const REGRAS_SENHA: { rotulo: string; teste: (s: string) => boolean }[] = [
  { rotulo: '8 a 72 caracteres', teste: (s) => s.length >= 8 && s.length <= 72 },
  { rotulo: 'uma letra maiúscula', teste: (s) => /[A-Z]/.test(s) },
  { rotulo: 'uma letra minúscula', teste: (s) => /[a-z]/.test(s) },
  { rotulo: 'um número', teste: (s) => /\d/.test(s) },
  { rotulo: 'um símbolo (ex.: @ # !)', teste: (s) => /[^A-Za-z0-9]/.test(s) },
];

export function senhaForte(c: AbstractControl): ValidationErrors | null {
  const v = `${c.value ?? ''}`;
  return REGRAS_SENHA.every((r) => r.teste(v)) ? null : { senhaFraca: true };
}

export function senhasIguais(g: AbstractControl): ValidationErrors | null {
  return g.get('senha')?.value === g.get('confirmacao')?.value ? null : { diferentes: true };
}

@Component({
  selector: 'app-cadastro',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    Vitrine,
  ],
  styleUrl: './acesso.scss',
  template: `
    <app-vitrine />
    <section class="painel">
      <form class="formulario-acesso" [formGroup]="form" (ngSubmit)="cadastrar()">
        <h1>Criar conta de investidor</h1>
        <p>Leva menos de um minuto.</p>

        @if (erro()) {
          <div class="alerta" role="alert"><mat-icon>error_outline</mat-icon> {{ erro() }}</div>
        }

        <mat-form-field>
          <mat-label>Nome completo</mat-label>
          <input matInput formControlName="nome" autocomplete="name" maxlength="100" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>E-mail</mat-label>
          <input matInput type="email" formControlName="email" autocomplete="email" />
          @if (form.controls.email.hasError('email')) {
            <mat-error>Informe um e-mail válido</mat-error>
          }
        </mat-form-field>
        <mat-form-field>
          <mat-label>Senha</mat-label>
          <input matInput type="password" formControlName="senha" autocomplete="new-password" />
        </mat-form-field>
        <ul class="regras" aria-label="Requisitos da senha">
          @for (r of regras(); track r.rotulo) {
            <li [class.ok]="r.ok">{{ r.ok ? '✓' : '•' }} {{ r.rotulo }}</li>
          }
        </ul>
        <mat-form-field>
          <mat-label>Confirmar senha</mat-label>
          <input
            matInput
            type="password"
            formControlName="confirmacao"
            autocomplete="new-password"
          />
          @if (form.hasError('diferentes') && form.controls.confirmacao.touched) {
            <mat-hint class="negativo">As senhas não conferem</mat-hint>
          }
        </mat-form-field>

        <button mat-flat-button type="submit" [disabled]="form.invalid || enviando()">
          Criar conta
        </button>
        <p class="alternativa">Já tem conta? <a routerLink="/login">Entrar</a></p>
      </form>
    </section>
  `,
})
export class CadastroPagina {
  private readonly sessao = inject(SessaoService);
  private readonly router = inject(Router);
  private readonly avisos = inject(AvisosService);

  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);

  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      nome: ['', [Validators.required, Validators.maxLength(100)]],
      email: ['', [Validators.required, Validators.email]],
      senha: ['', [Validators.required, senhaForte]],
      confirmacao: ['', Validators.required],
    },
    { validators: senhasIguais },
  );

  private readonly senha = toSignal(this.form.controls.senha.valueChanges, { initialValue: '' });
  protected readonly regras = computed(() =>
    REGRAS_SENHA.map((r) => ({ rotulo: r.rotulo, ok: r.teste(this.senha()) })),
  );

  protected cadastrar(): void {
    if (this.form.invalid) {
      return;
    }
    const { nome, email, senha } = this.form.getRawValue();
    this.enviando.set(true);
    this.erro.set(null);
    this.sessao
      .cadastrar(nome.trim(), email.trim(), senha)
      .pipe(switchMap(() => this.sessao.login(email, senha)))
      .subscribe({
        next: () => {
          this.enviando.set(false);
          this.avisos.sucesso('Conta criada! Bem-vindo à Vértice Invest.');
          void this.router.navigateByUrl('/inicio');
        },
        error: (e: unknown) => {
          this.enviando.set(false);
          this.erro.set(mensagemDeErro(e));
        },
      });
  }
}
