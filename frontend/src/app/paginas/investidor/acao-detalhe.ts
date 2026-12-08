import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Acao, HistoricoCotacao } from '../../core/modelos';
import { Cabecalho, Grafico, Kpi } from '../../shared/componentes';
import { DinheiroPipe, dinheiro, percentual, tom } from '../../shared/formatos';

/** Ficha da ação: cotação, conversão para BRL e gráfico do histórico de cotações. */
@Component({
  selector: 'app-acao-detalhe',
  imports: [RouterLink, DatePipe, MatIconModule, Cabecalho, Kpi, Grafico, DinheiroPipe],
  styles: `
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
    <a routerLink="/acoes" class="voltar"><mat-icon>arrow_back</mat-icon> Ações</a>
    @if (acao(); as a) {
      <app-cabecalho
        [titulo]="a.ticker + ' · ' + a.nomeEmpresa"
        [sobretitulo]="a.mercado === 'EUA' ? 'Bolsa americana' : 'B3'"
      />

      <section class="grade grade-kpi">
        <app-kpi
          rotulo="Cotação atual"
          icone="paid"
          [valor]="dinheiro(a.cotacaoAtual, a.moeda)"
          [detalhe]="'Fonte: ' + (a.fonteCotacao ?? '—')"
        />
        @if (a.moeda === 'USD') {
          <app-kpi
            rotulo="Em reais"
            icone="currency_exchange"
            [valor]="dinheiro(a.cotacaoEmBrl)"
            [detalhe]="'USD/BRL ' + dinheiro(a.taxaUsdBrl)"
          />
        }
        <app-kpi
          rotulo="Variação no período"
          icone="show_chart"
          [valor]="percentual(variacao())"
          [tom]="tom(variacao())"
          [detalhe]="historico().length + ' registros'"
        />
        <app-kpi
          rotulo="Máxima / mínima"
          icone="height"
          [valor]="dinheiro(extremos().max, a.moeda)"
          [detalhe]="'Mínima ' + dinheiro(extremos().min, a.moeda)"
        />
      </section>

      <section class="cartao" style="margin-bottom: 18px">
        <h2>Histórico de cotações</h2>
        <app-grafico
          [series]="[{ name: a.ticker, data: serie() }]"
          [chart]="{
            type: 'area',
            height: 320,
            toolbar: { show: false },
            zoom: { enabled: false },
          }"
          [opcoes]="{
            xaxis: { type: 'datetime' },
            stroke: { curve: 'smooth', width: 2 },
            fill: { type: 'gradient', gradient: { opacityFrom: 0.35, opacityTo: 0.02 } },
            colors: ['#0f766e'],
            tooltip: { x: { format: 'dd/MM/yyyy HH:mm' } },
          }"
          [descricao]="'Histórico de cotações de ' + a.ticker"
        />
      </section>

      <section class="cartao">
        <h2>Últimos registros</h2>
        <table class="tabela">
          <thead>
            <tr>
              <th>Data</th>
              <th class="num">Preço</th>
              <th>Fonte</th>
            </tr>
          </thead>
          <tbody>
            @for (h of historico().slice(0, 10); track h.id) {
              <tr>
                <td>{{ h.registradoEm | date: 'dd/MM/yyyy HH:mm' }}</td>
                <td class="num">{{ h.preco | dinheiro: a.moeda }}</td>
                <td class="suave">{{ h.fonte }}</td>
              </tr>
            }
          </tbody>
        </table>
      </section>
    }
  `,
})
export class AcaoDetalhePagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  protected readonly dinheiro = dinheiro;
  protected readonly percentual = percentual;
  protected readonly tom = tom;

  readonly id = input.required<string>();

  protected readonly acao = signal<Acao | null>(null);
  /** Mais recente primeiro (como a API devolve). */
  protected readonly historico = signal<HistoricoCotacao[]>([]);

  protected readonly serie = computed(() =>
    [...this.historico()]
      .reverse()
      .map((h) => ({ x: new Date(h.registradoEm).getTime(), y: Number(h.preco) })),
  );
  protected readonly variacao = computed(() => {
    const h = this.historico();
    if (h.length < 2) {
      return null;
    }
    const antigo = Number(h[h.length - 1].preco);
    return antigo ? ((Number(h[0].preco) - antigo) / antigo) * 100 : null;
  });
  protected readonly extremos = computed(() => {
    const precos = this.historico().map((h) => Number(h.preco));
    return precos.length
      ? { max: Math.max(...precos), min: Math.min(...precos) }
      : { max: null, min: null };
  });

  constructor() {
    effect(() => {
      const id = Number(this.id());
      forkJoin({ acao: this.api.acao(id), historico: this.api.historicoAcao(id) }).subscribe({
        next: ({ acao, historico }) => {
          this.acao.set(acao);
          this.historico.set(historico.content);
        },
        error: (e: unknown) => this.avisos.erro(e),
      });
    });
  }
}
