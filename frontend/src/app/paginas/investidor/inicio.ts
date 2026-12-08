import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { forkJoin, map, of, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Operacao, ResumoCarteira } from '../../core/modelos';
import { SessaoService } from '../../core/sessao.service';
import { Cabecalho, Grafico, Kpi, Vazio } from '../../shared/componentes';
import { DinheiroPipe, NumeroPipe, dinheiro, tom } from '../../shared/formatos';

/** Visão geral do investidor: patrimônio consolidado em BRL, distribuição e últimas operações. */
@Component({
  selector: 'app-inicio',
  imports: [
    RouterLink,
    DatePipe,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    Cabecalho,
    Kpi,
    Grafico,
    Vazio,
    DinheiroPipe,
    NumeroPipe,
  ],
  template: `
    <app-cabecalho
      [sobretitulo]="saudacao()"
      [titulo]="'Olá, ' + sessao.primeiroNome() + '!'"
      subtitulo="Seu patrimônio consolidado em reais, com câmbio PTAX do Banco Central."
    >
      <a mat-stroked-button routerLink="/acoes"><mat-icon>search</mat-icon> Explorar ações</a>
      <a mat-flat-button routerLink="/carteiras"><mat-icon>add</mat-icon> Nova carteira</a>
    </app-cabecalho>

    @if (carregando()) {
      <div class="carregando"><mat-spinner diameter="40" /></div>
    } @else if (resumos().length === 0) {
      <div class="cartao">
        <app-vazio
          icone="account_balance_wallet"
          titulo="Você ainda não tem carteiras"
          texto="Crie a primeira carteira escolhendo uma corretora registrada na CVM."
        >
          <a mat-flat-button routerLink="/carteiras">Criar carteira</a>
        </app-vazio>
      </div>
    } @else {
      <section class="grade grade-kpi">
        <app-kpi
          rotulo="Patrimônio total"
          icone="savings"
          [valor]="dinheiro(patrimonio())"
          detalhe="Consolidado em BRL"
        />
        <app-kpi
          rotulo="Lucro / prejuízo"
          icone="trending_up"
          [valor]="dinheiro(lucro())"
          [tom]="tom(lucro())"
          detalhe="Realizado + não realizado"
        />
        <app-kpi
          rotulo="Carteiras"
          icone="folder_open"
          [valor]="'' + resumos().length"
          [detalhe]="ativos() + ' posições abertas'"
        />
        <app-kpi
          rotulo="Dólar (USD/BRL)"
          icone="currency_exchange"
          [valor]="taxa() ? dinheiro(taxa()) : '—'"
          [detalhe]="fonteTaxa() === 'PTAX_BCB' ? 'PTAX venda — Banco Central' : 'Taxa de reserva'"
        />
      </section>

      <section class="grade grade-2">
        <div class="cartao">
          <header>
            <h2>Carteiras</h2>
            <a mat-button routerLink="/carteiras">Ver todas</a>
          </header>
          <table class="tabela">
            <thead>
              <tr>
                <th>Carteira</th>
                <th>Corretora</th>
                <th class="num">Ativos</th>
                <th class="num">Patrimônio</th>
                <th class="num">Resultado</th>
              </tr>
            </thead>
            <tbody>
              @for (r of resumos(); track r.carteiraId) {
                <tr>
                  <td>
                    <a [routerLink]="['/carteiras', r.carteiraId]">{{ r.nome }}</a>
                  </td>
                  <td class="suave">{{ r.corretoraNome }}</td>
                  <td class="num">{{ r.quantidadeAtivos }}</td>
                  <td class="num">{{ r.patrimonioTotalBrl | dinheiro }}</td>
                  <td class="num" [class]="'num ' + tom(r.lucroTotalBrl)">
                    {{ r.lucroTotalBrl | dinheiro }}
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <div class="cartao">
          <h2>Distribuição do patrimônio</h2>
          <app-grafico
            [series]="distribuicao().valores"
            [chart]="{ type: 'donut', height: 280 }"
            [opcoes]="{ labels: distribuicao().rotulos }"
            descricao="Distribuição do patrimônio por carteira"
          />
        </div>
      </section>

      <section class="cartao">
        <header>
          <h2>Últimas operações</h2>
          <a mat-button routerLink="/operacoes">Histórico completo</a>
        </header>
        @if (ultimas().length === 0) {
          <app-vazio icone="swap_vert" titulo="Nenhuma operação registrada" />
        } @else {
          <div class="tabela-rolagem">
            <table class="tabela">
              <thead>
                <tr>
                  <th>Data</th>
                  <th>Tipo</th>
                  <th>Ação</th>
                  <th>Carteira</th>
                  <th class="num">Qtd.</th>
                  <th class="num">Preço</th>
                  <th class="num">Total</th>
                </tr>
              </thead>
              <tbody>
                @for (o of ultimas(); track o.id) {
                  <tr>
                    <td>{{ o.executadaEm | date: 'dd/MM/yyyy' }}</td>
                    <td>
                      <span class="etiqueta" [class]="'etiqueta ' + o.tipo.toLowerCase()">{{
                        o.tipo
                      }}</span>
                    </td>
                    <td>
                      <span class="ticker">{{ o.ticker }}</span>
                    </td>
                    <td class="suave">{{ o.carteiraNome }}</td>
                    <td class="num">{{ o.quantidade | numero }}</td>
                    <td class="num">{{ o.precoUnitario | dinheiro: o.moeda }}</td>
                    <td class="num">{{ o.valorLiquido | dinheiro: o.moeda }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    }
  `,
})
export class InicioPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  protected readonly sessao = inject(SessaoService);
  protected readonly dinheiro = dinheiro;
  protected readonly tom = tom;

  protected readonly carregando = signal(true);
  protected readonly resumos = signal<ResumoCarteira[]>([]);
  protected readonly ultimas = signal<Operacao[]>([]);

  protected readonly patrimonio = computed(() =>
    this.resumos().reduce((s, r) => s + Number(r.patrimonioTotalBrl ?? 0), 0),
  );
  protected readonly lucro = computed(() =>
    this.resumos().reduce((s, r) => s + Number(r.lucroTotalBrl ?? 0), 0),
  );
  protected readonly ativos = computed(() =>
    this.resumos().reduce((s, r) => s + r.quantidadeAtivos, 0),
  );
  protected readonly taxa = computed(
    () => this.resumos().find((r) => r.taxaUsdBrl)?.taxaUsdBrl ?? null,
  );
  protected readonly fonteTaxa = computed(
    () => this.resumos().find((r) => r.fonteTaxa)?.fonteTaxa ?? null,
  );
  protected readonly distribuicao = computed(() => ({
    rotulos: this.resumos().map((r) => r.nome),
    valores: this.resumos().map((r) => Number(r.patrimonioTotalBrl ?? 0)),
  }));
  protected readonly saudacao = computed(() => {
    const h = new Date().getHours();
    return h < 12 ? 'Bom dia' : h < 18 ? 'Boa tarde' : 'Boa noite';
  });

  constructor() {
    this.api
      .carteiras()
      .pipe(
        switchMap((p) =>
          p.content.length ? forkJoin(p.content.map((c) => this.api.resumo(c.id))) : of([]),
        ),
        switchMap((resumos) =>
          this.api.operacoes({ size: 6 }).pipe(map((ops) => ({ resumos, ops }))),
        ),
      )
      .subscribe({
        next: ({ resumos, ops }) => {
          this.resumos.set(resumos);
          this.ultimas.set(ops.content);
          this.carregando.set(false);
        },
        error: (e: unknown) => {
          this.carregando.set(false);
          this.avisos.erro(e);
        },
      });
  }
}
