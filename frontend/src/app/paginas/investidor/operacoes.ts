import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Operacao, TipoOperacao } from '../../core/modelos';
import { Cabecalho, Vazio } from '../../shared/componentes';
import { DinheiroPipe, NumeroPipe, tom } from '../../shared/formatos';

/** Histórico de todas as operações do investidor, com filtro por tipo e paginação no servidor. */
@Component({
  selector: 'app-operacoes',
  imports: [
    DatePipe,
    MatButtonToggleModule,
    MatPaginatorModule,
    MatProgressSpinnerModule,
    Cabecalho,
    Vazio,
    DinheiroPipe,
    NumeroPipe,
  ],
  template: `
    <app-cabecalho titulo="Operações" subtitulo="Todas as compras e vendas das suas carteiras.">
      <mat-button-toggle-group
        [value]="tipo()"
        (change)="filtrar($event.value)"
        aria-label="Filtrar por tipo"
      >
        <mat-button-toggle value="">Todas</mat-button-toggle>
        <mat-button-toggle value="COMPRA">Compras</mat-button-toggle>
        <mat-button-toggle value="VENDA">Vendas</mat-button-toggle>
      </mat-button-toggle-group>
    </app-cabecalho>

    <section class="cartao">
      @if (carregando()) {
        <div class="carregando"><mat-spinner diameter="36" /></div>
      } @else if (itens().length === 0) {
        <app-vazio icone="swap_vert" titulo="Nenhuma operação encontrada" />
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
                <th class="num">Bruto</th>
                <th class="num">Custos</th>
                <th class="num">Líquido</th>
              </tr>
            </thead>
            <tbody>
              @for (o of itens(); track o.id) {
                <tr>
                  <td>{{ o.executadaEm | date: 'dd/MM/yyyy HH:mm' }}</td>
                  <td>
                    <span [class]="'etiqueta ' + o.tipo.toLowerCase()">{{ o.tipo }}</span>
                  </td>
                  <td>
                    <span class="ticker">{{ o.ticker }}</span>
                    <span class="suave miudo">{{ o.mercado === 'EUA' ? 'EUA' : 'B3' }}</span>
                  </td>
                  <td class="suave">{{ o.carteiraNome }}</td>
                  <td class="num">{{ o.quantidade | numero }}</td>
                  <td class="num">{{ o.precoUnitario | dinheiro: o.moeda }}</td>
                  <td class="num">{{ o.valorBruto | dinheiro: o.moeda }}</td>
                  <td class="num">
                    {{ o.corretagem + o.impostos + o.outrosCustos | dinheiro: o.moeda }}
                  </td>
                  <td class="num">{{ o.valorLiquido | dinheiro: o.moeda }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
      <mat-paginator
        [length]="total()"
        [pageIndex]="pagina()"
        [pageSize]="tamanho()"
        [pageSizeOptions]="[10, 20, 50]"
        (page)="mudarPagina($event)"
        aria-label="Paginação das operações"
      />
    </section>
  `,
})
export class OperacoesPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  protected readonly tom = tom;

  protected readonly carregando = signal(true);
  protected readonly itens = signal<Operacao[]>([]);
  protected readonly total = signal(0);
  protected readonly pagina = signal(0);
  protected readonly tamanho = signal(20);
  protected readonly tipo = signal<TipoOperacao | ''>('');

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.api.operacoes({ page: this.pagina(), size: this.tamanho(), tipo: this.tipo() }).subscribe({
      next: (p) => {
        this.itens.set(p.content);
        this.total.set(p.page.totalElements);
        this.carregando.set(false);
      },
      error: (e: unknown) => {
        this.carregando.set(false);
        this.avisos.erro(e);
      },
    });
  }

  protected filtrar(tipo: TipoOperacao | ''): void {
    this.tipo.set(tipo);
    this.pagina.set(0);
    this.carregar();
  }

  protected mudarPagina(e: PageEvent): void {
    this.pagina.set(e.pageIndex);
    this.tamanho.set(e.pageSize);
    this.carregar();
  }
}
