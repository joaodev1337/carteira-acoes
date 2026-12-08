import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatTooltipModule } from '@angular/material/tooltip';
import { filter, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Acao, Mercado } from '../../core/modelos';
import { Cabecalho, ConfirmarDialogo, DadosConfirmacao, Vazio } from '../../shared/componentes';
import { DinheiroPipe } from '../../shared/formatos';

/** Catálogo de ações (ADMIN): consulta o ticker no provedor (Brapi/Twelve Data) antes de cadastrar. */
@Component({
  selector: 'app-acoes-admin',
  imports: [
    ReactiveFormsModule,
    DatePipe,
    MatButtonModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatPaginatorModule,
    MatTooltipModule,
    Cabecalho,
    Vazio,
    DinheiroPipe,
  ],
  styles: `
    .cadastro {
      display: flex;
      gap: 12px;
      flex-wrap: wrap;
      align-items: flex-start;
    }
    .previa {
      display: flex;
      gap: 18px;
      align-items: center;
      flex-wrap: wrap;
      border: 1px solid var(--cor-borda);
      border-radius: 12px;
      padding: 14px 16px;
      margin-top: 6px;
    }
    .previa .preco {
      font-size: 1.3rem;
      font-weight: 700;
    }
  `,
  template: `
    <app-cabecalho
      titulo="Catálogo de ações"
      sobretitulo="Administração"
      subtitulo="B3 via Brapi · EUA via Twelve Data · câmbio PTAX do Banco Central."
    >
      <button mat-stroked-button (click)="atualizarTodas()" [disabled]="ocupado()">
        <mat-icon>sync</mat-icon> Atualizar todas
      </button>
    </app-cabecalho>

    <section class="cartao" style="margin-bottom: 18px">
      <h2>Adicionar ação</h2>
      <form class="cadastro" [formGroup]="form" (ngSubmit)="consultar()">
        <mat-form-field>
          <mat-label>Ticker</mat-label>
          <input
            matInput
            formControlName="ticker"
            placeholder="PETR4, AAPL…"
            maxlength="12"
            style="text-transform: uppercase"
          />
        </mat-form-field>
        <mat-button-toggle-group formControlName="mercado" aria-label="Mercado">
          <mat-button-toggle value="BRASIL">B3</mat-button-toggle>
          <mat-button-toggle value="EUA">EUA</mat-button-toggle>
        </mat-button-toggle-group>
        <button mat-flat-button type="submit" [disabled]="form.invalid || ocupado()">
          <mat-icon>manage_search</mat-icon> Consultar
        </button>
      </form>
      @if (previa(); as p) {
        <div class="previa">
          <span class="ticker">{{ p.ticker }}</span>
          <div>
            <strong>{{ p.nomeEmpresa }}</strong>
            <div class="suave miudo">
              Fonte: {{ p.fonteCotacao }} · {{ p.cotacaoEm | date: 'dd/MM/yyyy HH:mm' }}
            </div>
          </div>
          <span class="preco">{{ p.cotacaoAtual | dinheiro: p.moeda }}</span>
          @if (p.moeda === 'USD') {
            <span class="suave">≈ {{ p.cotacaoEmBrl | dinheiro }}</span>
          }
          @if (p.id) {
            <span class="etiqueta compra">Já está no catálogo</span>
          } @else {
            <button mat-flat-button (click)="cadastrar()" [disabled]="ocupado()">
              <mat-icon>add</mat-icon> Cadastrar
            </button>
          }
        </div>
      }
    </section>

    <section class="cartao">
      <h2>Ações cadastradas ({{ total() }})</h2>
      @if (acoes().length === 0) {
        <app-vazio icone="query_stats" titulo="Catálogo vazio" />
      } @else {
        <div class="tabela-rolagem">
          <table class="tabela">
            <thead>
              <tr>
                <th>Ticker</th>
                <th>Empresa</th>
                <th>Mercado</th>
                <th class="num">Cotação</th>
                <th>Fonte</th>
                <th>Atualizada</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (a of acoes(); track a.id) {
                <tr>
                  <td>
                    <span class="ticker">{{ a.ticker }}</span>
                  </td>
                  <td>{{ a.nomeEmpresa }}</td>
                  <td>{{ a.mercado === 'EUA' ? 'EUA' : 'B3' }}</td>
                  <td class="num">{{ a.cotacaoAtual | dinheiro: a.moeda }}</td>
                  <td>
                    <span class="etiqueta" [class.simulado]="a.fonteCotacao === 'SIMULADO'">{{
                      a.fonteCotacao
                    }}</span>
                  </td>
                  <td class="suave">{{ a.cotacaoEm | date: 'dd/MM HH:mm' }}</td>
                  <td class="acoes-linha">
                    <button
                      mat-icon-button
                      (click)="atualizar(a)"
                      matTooltip="Atualizar cotação"
                      [attr.aria-label]="'Atualizar cotação de ' + a.ticker"
                    >
                      <mat-icon>refresh</mat-icon>
                    </button>
                    <button
                      mat-icon-button
                      (click)="excluir(a)"
                      matTooltip="Excluir"
                      [attr.aria-label]="'Excluir ' + a.ticker"
                    >
                      <mat-icon>delete</mat-icon>
                    </button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
      <mat-paginator
        [length]="total()"
        [pageIndex]="pagina()"
        [pageSize]="20"
        (page)="mudarPagina($event)"
        aria-label="Paginação do catálogo"
      />
    </section>
  `,
})
export class AcoesAdminPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  private readonly dialogo = inject(MatDialog);

  protected readonly acoes = signal<Acao[]>([]);
  protected readonly total = signal(0);
  protected readonly pagina = signal(0);
  protected readonly previa = signal<Acao | null>(null);
  protected readonly ocupado = signal(false);

  protected readonly form = inject(NonNullableFormBuilder).group({
    ticker: ['', [Validators.required, Validators.pattern(/^\s*[A-Za-z0-9.\-]{1,12}\s*$/)]],
    mercado: ['BRASIL' as Mercado, Validators.required],
  });

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.api.acoes({ page: this.pagina(), size: 20 }).subscribe({
      next: (p) => {
        this.acoes.set(p.content);
        this.total.set(p.page.totalElements);
      },
      error: (e: unknown) => this.avisos.erro(e),
    });
  }

  protected mudarPagina(e: PageEvent): void {
    this.pagina.set(e.pageIndex);
    this.carregar();
  }

  private executar<T>(chamada: import('rxjs').Observable<T>, sucesso: (r: T) => void): void {
    this.ocupado.set(true);
    chamada.subscribe({
      next: (r) => {
        this.ocupado.set(false);
        sucesso(r);
      },
      error: (e: unknown) => {
        this.ocupado.set(false);
        this.avisos.erro(e);
      },
    });
  }

  protected consultar(): void {
    const { ticker, mercado } = this.form.getRawValue();
    this.previa.set(null);
    this.executar(this.api.consultarTicker(ticker.trim().toUpperCase(), mercado), (a) =>
      this.previa.set(a),
    );
  }

  protected cadastrar(): void {
    const { ticker, mercado } = this.form.getRawValue();
    this.executar(this.api.cadastrarAcao(ticker, mercado), (a) => {
      this.avisos.sucesso(`${a.ticker} adicionada ao catálogo.`);
      this.previa.set(null);
      this.form.reset({ ticker: '', mercado });
      this.carregar();
    });
  }

  protected atualizar(a: Acao): void {
    this.executar(this.api.atualizarCotacao(a.id!), (nova) => {
      this.avisos.sucesso(`${nova.ticker}: cotação atualizada (${nova.fonteCotacao}).`);
      this.acoes.update((lista) => lista.map((x) => (x.id === nova.id ? nova : x)));
    });
  }

  protected atualizarTodas(): void {
    this.executar(this.api.atualizarTodasCotacoes(), (r) => {
      this.avisos.sucesso(
        `${r.atualizadas}/${r.total} cotações atualizadas, ${r.falhas} falha(s).`,
      );
      this.carregar();
    });
  }

  protected excluir(a: Acao): void {
    const dados: DadosConfirmacao = {
      titulo: 'Excluir ação',
      mensagem: `Excluir ${a.ticker} do catálogo? Não é possível excluir ações que já têm operações.`,
      confirmar: 'Excluir',
      perigo: true,
    };
    this.dialogo
      .open(ConfirmarDialogo, { data: dados })
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.excluirAcao(a.id!)),
      )
      .subscribe({
        next: () => {
          this.avisos.sucesso(`${a.ticker} excluída.`);
          this.carregar();
        },
        error: (e: unknown) => this.avisos.erro(e),
      });
  }
}
