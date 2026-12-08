import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { RouterLink } from '@angular/router';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Acao, Mercado } from '../../core/modelos';
import { Cabecalho, Vazio } from '../../shared/componentes';
import { DinheiroPipe } from '../../shared/formatos';

/** Catálogo de ações disponível ao investidor (B3 e EUA), com busca e filtro de mercado. */
@Component({
  selector: 'app-acoes',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    DatePipe,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatButtonToggleModule,
    MatPaginatorModule,
    Cabecalho,
    Vazio,
    DinheiroPipe,
  ],
  template: `
    <app-cabecalho
      titulo="Ações"
      subtitulo="Catálogo de ativos com cotação atual. Ações dos EUA aparecem também em reais."
    />

    <section class="cartao">
      <div class="barra-filtros">
        <mat-form-field>
          <mat-label>Buscar por ticker ou empresa</mat-label>
          <input matInput [formControl]="busca" />
          <mat-icon matSuffix>search</mat-icon>
        </mat-form-field>
        <mat-button-toggle-group
          [value]="mercado()"
          (change)="filtrarMercado($event.value)"
          aria-label="Mercado"
        >
          <mat-button-toggle value="">Todos</mat-button-toggle>
          <mat-button-toggle value="BRASIL">B3</mat-button-toggle>
          <mat-button-toggle value="EUA">EUA</mat-button-toggle>
        </mat-button-toggle-group>
      </div>

      @if (itens().length === 0) {
        <app-vazio icone="query_stats" titulo="Nenhuma ação encontrada" />
      } @else {
        <div class="tabela-rolagem">
          <table class="tabela">
            <thead>
              <tr>
                <th>Ticker</th>
                <th>Empresa</th>
                <th>Mercado</th>
                <th class="num">Cotação</th>
                <th class="num">Em reais</th>
                <th>Atualizada</th>
                <th>Fonte</th>
              </tr>
            </thead>
            <tbody>
              @for (a of itens(); track a.id) {
                <tr>
                  <td>
                    <a class="ticker" [routerLink]="['/acoes', a.id]">{{ a.ticker }}</a>
                  </td>
                  <td>{{ a.nomeEmpresa }}</td>
                  <td>{{ a.mercado === 'EUA' ? 'EUA' : 'B3' }}</td>
                  <td class="num">{{ a.cotacaoAtual | dinheiro: a.moeda }}</td>
                  <td class="num">{{ a.cotacaoEmBrl | dinheiro }}</td>
                  <td class="suave">{{ a.cotacaoEm | date: 'dd/MM HH:mm' }}</td>
                  <td>
                    <span class="etiqueta" [class.simulado]="a.fonteCotacao === 'SIMULADO'">{{
                      a.fonteCotacao
                    }}</span>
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
export class AcoesPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);

  protected readonly busca = new FormControl('', { nonNullable: true });
  protected readonly mercado = signal<Mercado | ''>('');
  protected readonly itens = signal<Acao[]>([]);
  protected readonly total = signal(0);
  protected readonly pagina = signal(0);

  constructor() {
    this.busca.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(inject(DestroyRef)))
      .subscribe(() => {
        this.pagina.set(0);
        this.carregar();
      });
    this.carregar();
  }

  carregar(): void {
    this.api
      .acoes({ busca: this.busca.value, mercado: this.mercado(), page: this.pagina(), size: 20 })
      .subscribe({
        next: (p) => {
          this.itens.set(p.content);
          this.total.set(p.page.totalElements);
        },
        error: (e: unknown) => this.avisos.erro(e),
      });
  }

  protected filtrarMercado(m: Mercado | ''): void {
    this.mercado.set(m);
    this.pagina.set(0);
    this.carregar();
  }

  protected mudarPagina(e: PageEvent): void {
    this.pagina.set(e.pageIndex);
    this.carregar();
  }
}
