import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { filter, forkJoin, map, of, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Carteira, Corretora, ResumoCarteira } from '../../core/modelos';
import { Cabecalho, ConfirmarDialogo, DadosConfirmacao, Vazio } from '../../shared/componentes';
import { DinheiroPipe, tom } from '../../shared/formatos';

interface CarteiraComResumo {
  carteira: Carteira;
  resumo: ResumoCarteira | null;
}

@Component({
  selector: 'app-carteiras',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatIconModule,
    MatMenuModule,
    MatProgressSpinnerModule,
    Cabecalho,
    Vazio,
    DinheiroPipe,
  ],
  styles: `
    .carteira-cartao {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
    .carteira-cartao header {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      margin: 0;
    }
    .carteira-cartao h3 {
      margin: 0;
      font-size: 1.1rem;
    }
    .carteira-cartao h3 a {
      color: inherit;
      text-decoration: none;
    }
    .valor {
      font-size: 1.45rem;
      font-weight: 700;
      font-variant-numeric: tabular-nums;
    }
    .rodape {
      display: flex;
      justify-content: space-between;
      color: var(--cor-suave);
      font-size: 0.85rem;
    }
    .nova {
      border-style: dashed;
      background: #fbfcfb;
    }
  `,
  template: `
    <app-cabecalho
      titulo="Minhas carteiras"
      subtitulo="Cada carteira fica em uma corretora validada na CVM e guarda suas posições e operações."
    />

    <section class="cartao nova" style="margin-bottom: 18px">
      <h2>{{ editando() ? 'Renomear carteira' : 'Nova carteira' }}</h2>
      <form class="formulario" [formGroup]="form" (ngSubmit)="salvar()">
        <mat-form-field>
          <mat-label>Nome da carteira</mat-label>
          <input matInput formControlName="nome" maxlength="80" placeholder="Ex.: Dividendos" />
        </mat-form-field>
        @if (!editando()) {
          <mat-form-field>
            <mat-label>Corretora</mat-label>
            <mat-select formControlName="corretoraId">
              @for (c of corretoras(); track c.id) {
                <mat-option [value]="c.id">{{ c.nomeFantasia || c.razaoSocial }}</mat-option>
              }
            </mat-select>
            @if (corretoras().length === 0) {
              <mat-hint>Nenhuma corretora cadastrada ainda — peça ao administrador.</mat-hint>
            }
          </mat-form-field>
        }
        <div class="linha-botoes largo">
          @if (editando()) {
            <button mat-button type="button" (click)="cancelarEdicao()">Cancelar</button>
          }
          <button mat-flat-button type="submit" [disabled]="!formValido() || salvando()">
            <mat-icon>{{ editando() ? 'save' : 'add' }}</mat-icon>
            {{ editando() ? 'Salvar nome' : 'Criar carteira' }}
          </button>
        </div>
      </form>
    </section>

    @if (carregando()) {
      <div class="carregando"><mat-spinner diameter="40" /></div>
    } @else if (itens().length === 0) {
      <div class="cartao">
        <app-vazio
          icone="account_balance_wallet"
          titulo="Nenhuma carteira ainda"
          texto="Use o formulário acima para criar a primeira."
        />
      </div>
    } @else {
      <section class="grade grade-cartoes">
        @for (i of itens(); track i.carteira.id) {
          <article class="cartao carteira-cartao">
            <header>
              <div>
                <h3>
                  <a [routerLink]="['/carteiras', i.carteira.id]">{{ i.carteira.nome }}</a>
                </h3>
                <span class="suave miudo">{{ i.carteira.corretoraNome }}</span>
              </div>
              <button
                mat-icon-button
                [matMenuTriggerFor]="menu"
                [attr.aria-label]="'Opções de ' + i.carteira.nome"
              >
                <mat-icon>more_vert</mat-icon>
              </button>
              <mat-menu #menu="matMenu">
                <button mat-menu-item (click)="editar(i.carteira)">
                  <mat-icon>edit</mat-icon> Renomear
                </button>
                <button mat-menu-item (click)="excluir(i.carteira)">
                  <mat-icon>delete</mat-icon> Excluir
                </button>
              </mat-menu>
            </header>
            <span class="valor">{{ i.resumo?.patrimonioTotalBrl | dinheiro }}</span>
            <div class="rodape">
              <span>{{ i.resumo?.quantidadeAtivos ?? 0 }} ativo(s)</span>
              <span [class]="tom(i.resumo?.lucroTotalBrl)">{{
                i.resumo?.lucroTotalBrl | dinheiro
              }}</span>
            </div>
            <a mat-stroked-button [routerLink]="['/carteiras', i.carteira.id]">Abrir carteira</a>
          </article>
        }
      </section>
    }
  `,
})
export class CarteirasPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  private readonly dialogo = inject(MatDialog);
  protected readonly tom = tom;

  protected readonly carregando = signal(true);
  protected readonly salvando = signal(false);
  protected readonly itens = signal<CarteiraComResumo[]>([]);
  protected readonly corretoras = signal<Corretora[]>([]);
  protected readonly editando = signal<Carteira | null>(null);

  protected readonly form = inject(NonNullableFormBuilder).group({
    nome: ['', [Validators.required, Validators.maxLength(80)]],
    corretoraId: [0],
  });

  constructor() {
    this.api.corretoras({ size: 100 }).subscribe({
      next: (p) => this.corretoras.set(p.content),
      error: (e: unknown) => this.avisos.erro(e),
    });
    this.carregar();
  }

  protected formValido(): boolean {
    const v = this.form.getRawValue();
    return v.nome.trim().length > 0 && (this.editando() !== null || v.corretoraId > 0);
  }

  carregar(): void {
    this.carregando.set(true);
    this.api
      .carteiras()
      .pipe(
        switchMap((p) =>
          p.content.length
            ? forkJoin(
                p.content.map((c) =>
                  this.api.resumo(c.id).pipe(map((resumo) => ({ carteira: c, resumo }))),
                ),
              )
            : of([] as CarteiraComResumo[]),
        ),
      )
      .subscribe({
        next: (itens) => {
          this.itens.set(itens);
          this.carregando.set(false);
        },
        error: (e: unknown) => {
          this.carregando.set(false);
          this.avisos.erro(e);
        },
      });
  }

  protected salvar(): void {
    if (!this.formValido()) {
      return;
    }
    const { nome, corretoraId } = this.form.getRawValue();
    const alvo = this.editando();
    const pedido = alvo
      ? this.api.renomearCarteira(alvo.id, nome.trim())
      : this.api.criarCarteira(nome.trim(), corretoraId);
    this.salvando.set(true);
    pedido.subscribe({
      next: (c) => {
        this.salvando.set(false);
        this.avisos.sucesso(alvo ? 'Carteira renomeada.' : `Carteira "${c.nome}" criada.`);
        this.cancelarEdicao();
        this.carregar();
      },
      error: (e: unknown) => {
        this.salvando.set(false);
        this.avisos.erro(e);
      },
    });
  }

  protected editar(c: Carteira): void {
    this.editando.set(c);
    this.form.patchValue({ nome: c.nome });
  }

  protected cancelarEdicao(): void {
    this.editando.set(null);
    this.form.reset({ nome: '', corretoraId: 0 });
  }

  protected excluir(c: Carteira): void {
    const dados: DadosConfirmacao = {
      titulo: 'Excluir carteira',
      mensagem: `Excluir "${c.nome}"? Só é possível excluir carteiras sem operações.`,
      confirmar: 'Excluir',
      perigo: true,
    };
    this.dialogo
      .open(ConfirmarDialogo, { data: dados })
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.excluirCarteira(c.id)),
      )
      .subscribe({
        next: () => {
          this.avisos.sucesso('Carteira excluída.');
          this.carregar();
        },
        error: (e: unknown) => this.avisos.erro(e),
      });
  }
}
