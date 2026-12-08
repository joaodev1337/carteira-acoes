import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { AvisosService } from '../../core/avisos.service';
import { SessaoService } from '../../core/sessao.service';
import { Cabecalho } from '../../shared/componentes';
import { senhaForte, senhasIguais } from '../publico/cadastro';

/** Dados da conta e troca de senha (usada nas duas áreas). */
@Component({
  selector: 'app-conta',
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatButtonModule, Cabecalho],
  styles: `
    dl {
      display: grid;
      grid-template-columns: 140px 1fr;
      gap: 10px;
      margin: 0;
    }
    dt {
      color: var(--cor-suave);
    }
    dd {
      margin: 0;
      font-weight: 500;
    }
    form {
      max-width: 460px;
    }
    mat-form-field {
      width: 100%;
    }
  `,
  template: `
    <app-cabecalho titulo="Minha conta" subtitulo="Seus dados de acesso." />
    <section class="grade grade-2">
      <div class="cartao">
        <h2>Alterar senha</h2>
        <form [formGroup]="form" (ngSubmit)="salvar()">
          <mat-form-field>
            <mat-label>Senha atual</mat-label>
            <input
              matInput
              type="password"
              formControlName="senhaAtual"
              autocomplete="current-password"
            />
          </mat-form-field>
          <mat-form-field>
            <mat-label>Nova senha</mat-label>
            <input matInput type="password" formControlName="senha" autocomplete="new-password" />
            <mat-hint>8+ caracteres com maiúscula, minúscula, número e símbolo</mat-hint>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Confirmar nova senha</mat-label>
            <input
              matInput
              type="password"
              formControlName="confirmacao"
              autocomplete="new-password"
            />
          </mat-form-field>
          <button mat-flat-button type="submit" [disabled]="form.invalid || enviando()">
            Alterar senha
          </button>
        </form>
      </div>
      <div class="cartao">
        <h2>Perfil</h2>
        <dl>
          <dt>Nome</dt>
          <dd>{{ sessao.usuario()?.nome }}</dd>
          <dt>E-mail</dt>
          <dd>{{ sessao.usuario()?.email }}</dd>
          <dt>Perfil</dt>
          <dd>{{ sessao.ehAdmin() ? 'Administrador' : 'Investidor' }}</dd>
        </dl>
      </div>
    </section>
  `,
})
export class ContaPagina {
  protected readonly sessao = inject(SessaoService);
  private readonly avisos = inject(AvisosService);
  protected readonly enviando = signal(false);

  protected readonly form = inject(NonNullableFormBuilder).group(
    {
      senhaAtual: ['', Validators.required],
      senha: ['', [Validators.required, senhaForte]],
      confirmacao: ['', Validators.required],
    },
    { validators: senhasIguais },
  );

  protected salvar(): void {
    if (this.form.invalid) {
      return;
    }
    const { senhaAtual, senha } = this.form.getRawValue();
    this.enviando.set(true);
    this.sessao.alterarSenha(senhaAtual, senha).subscribe({
      next: () => {
        this.enviando.set(false);
        this.form.reset();
        this.avisos.sucesso('Senha alterada com sucesso.');
      },
      error: (e: unknown) => {
        this.enviando.set(false);
        this.avisos.erro(e);
      },
    });
  }
}
