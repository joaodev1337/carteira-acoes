import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Operacao, Posicao, ResumoCarteira, TipoOperacao } from '../../core/modelos';
import { Cabecalho, Grafico, Kpi, Vazio } from '../../shared/componentes';
import { DinheiroPipe, NumeroPipe, PercentualPipe, dinheiro, tom } from '../../shared/formatos';
import { DadosOperacao, OperacaoDialogo } from './operacao-dialogo';

@Component({
  selector: 'app-carteira-detalhe',
  imports: [
    RouterLink,
    DatePipe,
    MatButtonModule,
    MatIconModule,
    MatTabsModule,
    MatProgressSpinnerModule,
    Cabecalho,
    Kpi,
    Grafico,
    Vazio,
    DinheiroPipe,
    NumeroPipe,
    PercentualPipe,
  ],
  styles: `
    .moedas {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
      gap: 14px;
    }
    .moeda {
      border: 1px solid var(--cor-borda);
      border-radius: 12px;
      padding: 14px 16px;
    }
    .moeda dl {
      display: grid;
      grid-template-columns: 1fr auto;
      gap: 6px 12px;
      margin: 10px 0 0;
      font-size: 0.88rem;
    }
    .moeda dt {
      color: var(--cor-suave);
    }
    .moeda dd {
      margin: 0;
      text-align: right;
      font-variant-numeric: tabular-nums;
    }
    .voltar {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      text-decoration: none;
      font-size: 0.88rem;
      margin-bottom: 8px;
    }
  `,
  template: `
    <a routerLink="/carteiras" class="voltar"><mat-icon>arrow_back</mat-icon> Carteiras</a>
    @if (carregando()) {
      <div class="carregando"><mat-spinner diameter="40" /></div>
    } @else if (resumo(); as r) {
      <app-cabecalho
        [titulo]="r.nome"
        [subtitulo]="'Corretora: ' + r.corretoraNome"
        sobretitulo="Carteira"
      >
        <button mat-stroked-button (click)="abrir('VENDA')" [disabled]="posicoes().length === 0">
          <mat-icon>remove_circle_outline</mat-icon> Vender
        </button>
        <button mat-flat-button (click)="abrir('COMPRA')">
          <mat-icon>add_shopping_cart</mat-icon> Comprar
        </button>
      </app-cabecalho>

      <section class="grade grade-kpi">
        <app-kpi
          rotulo="Patrimônio (BRL)"
          icone="savings"
          [valor]="dinheiro(r.patrimonioTotalBrl)"
        />
        <app-kpi
          rotulo="Resultado total (BRL)"
          icone="insights"
          [valor]="dinheiro(r.lucroTotalBrl)"
          [tom]="tom(r.lucroTotalBrl)"
        />
        <app-kpi rotulo="Ativos" icone="pie_chart" [valor]="'' + r.quantidadeAtivos" />
        <app-kpi
          rotulo="USD/BRL"
          icone="currency_exchange"
          [valor]="r.taxaUsdBrl ? dinheiro(r.taxaUsdBrl) : '—'"
          [detalhe]="r.fonteTaxa === 'PTAX_BCB' ? 'PTAX — Banco Central' : (r.fonteTaxa ?? '')"
        />
      </section>

      <mat-tab-group class="cartao" animationDuration="150ms" mat-stretch-tabs="false">
        <mat-tab label="Posições">
          @if (posicoes().length === 0) {
            <app-vazio
              icone="inventory_2"
              titulo="Carteira vazia"
              texto="Registre a primeira compra para montar a posição."
            />
          } @else {
            <div class="tabela-rolagem">
              <table class="tabela">
                <thead>
                  <tr>
                    <th>Ação</th>
                    <th class="num">Qtd.</th>
                    <th class="num">Preço médio</th>
                    <th class="num">Cotação</th>
                    <th class="num">Valor atual</th>
                    <th class="num">Lucro realizado</th>
                    <th class="num">Não realizado</th>
                    <th class="num">Rentab.</th>
                  </tr>
                </thead>
                <tbody>
                  @for (p of posicoes(); track p.acaoId) {
                    <tr>
                      <td>
                        <a [routerLink]="['/acoes', p.acaoId]" class="ticker">{{ p.ticker }}</a>
                        <div class="suave miudo">{{ p.nomeEmpresa }}</div>
                      </td>
                      <td class="num">{{ p.quantidade | numero }}</td>
                      <td class="num">{{ p.precoMedio | dinheiro: p.moeda }}</td>
                      <td class="num">{{ p.cotacaoAtual | dinheiro: p.moeda }}</td>
                      <td class="num">
                        {{ p.valorAtual | dinheiro: p.moeda }}
                        @if (p.moeda === 'USD') {
                          <div class="suave miudo">{{ p.valorAtualEmBrl | dinheiro }}</div>
                        }
                      </td>
                      <td class="num" [class]="'num ' + tom(p.lucroRealizado)">
                        {{ p.lucroRealizado | dinheiro: p.moeda }}
                      </td>
                      <td class="num" [class]="'num ' + tom(p.lucroNaoRealizado)">
                        {{ p.lucroNaoRealizado | dinheiro: p.moeda }}
                      </td>
                      <td class="num" [class]="'num ' + tom(p.rentabilidadePercentual)">
                        {{ p.rentabilidadePercentual | percentual }}
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </mat-tab>

        <mat-tab label="Alocação">
          <div class="grade grade-2" style="margin-top: 14px">
            <app-grafico
              [series]="alocacao().valores"
              [chart]="{ type: 'pie', height: 300 }"
              [opcoes]="{ labels: alocacao().rotulos }"
              descricao="Alocação da carteira por ação (em BRL)"
            />
            <div class="moedas">
              @for (m of moedasComDados(); track m.moeda) {
                <div class="moeda">
                  <strong>{{ m.moeda === 'BRL' ? 'Brasil (BRL)' : 'EUA (USD)' }}</strong>
                  <dl>
                    <dt>Valor atual</dt>
                    <dd>{{ m.valorAtual | dinheiro: m.moeda }}</dd>
                    <dt>Investido</dt>
                    <dd>{{ m.valorInvestidoAtual | dinheiro: m.moeda }}</dd>
                    <dt>Total comprado</dt>
                    <dd>{{ m.valorTotalComprado | dinheiro: m.moeda }}</dd>
                    <dt>Total vendido</dt>
                    <dd>{{ m.valorTotalVendido | dinheiro: m.moeda }}</dd>
                    <dt>Lucro realizado</dt>
                    <dd [class]="tom(m.lucroRealizado)">
                      {{ m.lucroRealizado | dinheiro: m.moeda }}
                    </dd>
                    <dt>Não realizado</dt>
                    <dd [class]="tom(m.lucroNaoRealizado)">
                      {{ m.lucroNaoRealizado | dinheiro: m.moeda }}
                    </dd>
                  </dl>
                </div>
              }
            </div>
          </div>
        </mat-tab>

        <mat-tab label="Histórico">
          @if (historico().length === 0) {
            <app-vazio icone="history" titulo="Sem operações nesta carteira" />
          } @else {
            <div class="tabela-rolagem">
              <table class="tabela">
                <thead>
                  <tr>
                    <th>Data</th>
                    <th>Tipo</th>
                    <th>Ação</th>
                    <th class="num">Qtd.</th>
                    <th class="num">Preço</th>
                    <th class="num">Custos</th>
                    <th class="num">Total</th>
                    <th class="num">PM após</th>
                    <th class="num">Resultado</th>
                  </tr>
                </thead>
                <tbody>
                  @for (o of historico(); track o.id) {
                    <tr>
                      <td>{{ o.executadaEm | date: 'dd/MM/yyyy HH:mm' }}</td>
                      <td>
                        <span [class]="'etiqueta ' + o.tipo.toLowerCase()">{{ o.tipo }}</span>
                      </td>
                      <td>
                        <span class="ticker">{{ o.ticker }}</span>
                      </td>
                      <td class="num">{{ o.quantidade | numero }}</td>
                      <td class="num">{{ o.precoUnitario | dinheiro: o.moeda }}</td>
                      <td class="num">
                        {{ o.corretagem + o.impostos + o.outrosCustos | dinheiro: o.moeda }}
                      </td>
                      <td class="num">{{ o.valorLiquido | dinheiro: o.moeda }}</td>
                      <td class="num">{{ o.precoMedioCompra | dinheiro: o.moeda }}</td>
                      <td class="num" [class]="'num ' + tom(o.resultadoVenda)">
                        {{ o.tipo === 'VENDA' ? (o.resultadoVenda | dinheiro: o.moeda) : '—' }}
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </mat-tab>
      </mat-tab-group>
    }
  `,
})
export class CarteiraDetalhePagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  private readonly dialogo = inject(MatDialog);
  protected readonly dinheiro = dinheiro;
  protected readonly tom = tom;

  /** :id da rota (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly carregando = signal(true);
  protected readonly resumo = signal<ResumoCarteira | null>(null);
  protected readonly posicoes = signal<Posicao[]>([]);
  protected readonly historico = signal<Operacao[]>([]);

  /** Só as moedas em que a carteira já operou (carteira só de B3 não mostra bloco USD zerado). */
  protected readonly moedasComDados = computed(() =>
    (this.resumo()?.resumosPorMoeda ?? []).filter((m) => Number(m.valorTotalComprado) > 0),
  );

  protected readonly alocacao = computed(() => {
    const abertas = this.posicoes().filter((p) => p.quantidade > 0);
    return {
      rotulos: abertas.map((p) => p.ticker),
      valores: abertas.map((p) => Number(p.valorAtualEmBrl ?? p.valorAtual ?? 0)),
    };
  });

  constructor() {
    effect(() => this.carregar(Number(this.id())));
  }

  carregar(id: number): void {
    forkJoin({
      resumo: this.api.resumo(id),
      posicoes: this.api.posicoes(id),
      historico: this.api.historicoCarteira(id),
    }).subscribe({
      next: ({ resumo, posicoes, historico }) => {
        this.resumo.set(resumo);
        this.posicoes.set(posicoes.content);
        this.historico.set(historico.content);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.carregando.set(false);
        this.avisos.erro(e);
      },
    });
  }

  protected abrir(tipo: TipoOperacao): void {
    const r = this.resumo();
    if (!r) {
      return;
    }
    const dados: DadosOperacao = {
      tipo,
      carteiraId: r.carteiraId,
      carteiraNome: r.nome,
      posicoes: this.posicoes(),
    };
    this.dialogo
      .open(OperacaoDialogo, { data: dados, width: '640px', maxWidth: '95vw' })
      .afterClosed()
      .subscribe((op?: Operacao) => {
        if (op) {
          this.avisos.sucesso(
            `${op.tipo === 'COMPRA' ? 'Compra' : 'Venda'} de ${op.quantidade} ${op.ticker} registrada.`,
          );
          this.carregar(r.carteiraId);
        }
      });
  }
}
