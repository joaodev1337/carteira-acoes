import { Component, inject, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { NgApexchartsModule } from 'ng-apexcharts';
import type {
  ApexAxisChartSeries,
  ApexChart,
  ApexNonAxisChartSeries,
  ApexOptions,
} from 'ng-apexcharts';

/** Cabeçalho de página: título, subtítulo e ações (conteúdo projetado). */
@Component({
  selector: 'app-cabecalho',
  template: `
    <header class="cabecalho">
      <div>
        @if (sobretitulo()) {
          <span class="sobretitulo">{{ sobretitulo() }}</span>
        }
        <h1>{{ titulo() }}</h1>
        @if (subtitulo()) {
          <p>{{ subtitulo() }}</p>
        }
      </div>
      <div class="acoes"><ng-content /></div>
    </header>
  `,
})
export class Cabecalho {
  readonly titulo = input.required<string>();
  readonly subtitulo = input<string>();
  readonly sobretitulo = input<string>();
}

/** Indicador numérico em destaque. */
@Component({
  selector: 'app-kpi',
  imports: [MatIconModule],
  template: `
    <div class="kpi" [class]="'kpi tom-' + tom()">
      <div class="kpi-topo">
        <span class="kpi-rotulo">{{ rotulo() }}</span>
        @if (icone()) {
          <mat-icon aria-hidden="true">{{ icone() }}</mat-icon>
        }
      </div>
      <strong class="kpi-valor">{{ valor() }}</strong>
      @if (detalhe()) {
        <small class="kpi-detalhe">{{ detalhe() }}</small>
      }
    </div>
  `,
})
export class Kpi {
  readonly rotulo = input.required<string>();
  readonly valor = input.required<string>();
  readonly detalhe = input<string>();
  readonly icone = input<string>();
  readonly tom = input<'positivo' | 'negativo' | 'neutro'>('neutro');
}

/** Bloco para listas vazias. */
@Component({
  selector: 'app-vazio',
  imports: [MatIconModule],
  template: `
    <div class="vazio">
      <mat-icon aria-hidden="true">{{ icone() }}</mat-icon>
      <strong>{{ titulo() }}</strong>
      @if (texto()) {
        <p>{{ texto() }}</p>
      }
      <ng-content />
    </div>
  `,
})
export class Vazio {
  readonly titulo = input.required<string>();
  readonly texto = input<string>();
  readonly icone = input('inbox');
}

/**
 * Embrulho do ApexCharts. No jsdom dos testes (sem motor de layout) o gráfico vira um texto
 * acessível, e o resto da tela continua testável.
 */
@Component({
  selector: 'app-grafico',
  imports: [NgApexchartsModule],
  template: `
    @if (suportado) {
      <apx-chart
        [series]="series()"
        [chart]="chart()"
        [labels]="opcoes().labels ?? []"
        [colors]="opcoes().colors ?? paleta"
        [xaxis]="opcoes().xaxis ?? {}"
        [yaxis]="opcoes().yaxis ?? {}"
        [stroke]="opcoes().stroke ?? {}"
        [fill]="opcoes().fill ?? {}"
        [dataLabels]="opcoes().dataLabels ?? { enabled: false }"
        [legend]="opcoes().legend ?? { position: 'bottom' }"
        [tooltip]="opcoes().tooltip ?? {}"
        [plotOptions]="opcoes().plotOptions ?? {}"
        [grid]="opcoes().grid ?? { borderColor: '#e6ebe9' }"
      />
    } @else {
      <div class="grafico-indisponivel" role="img" [attr.aria-label]="descricao()">
        {{ descricao() }}
      </div>
    }
  `,
})
export class Grafico {
  readonly series = input.required<ApexAxisChartSeries | ApexNonAxisChartSeries>();
  readonly chart = input.required<ApexChart>();
  readonly opcoes = input<ApexOptions>({});
  readonly descricao = input('Gráfico');
  protected readonly paleta = ['#0f766e', '#f59e0b', '#6366f1', '#ec4899', '#0ea5e9', '#84cc16'];
  protected readonly suportado =
    typeof navigator !== 'undefined' && !/jsdom/i.test(navigator.userAgent);
}

export interface DadosConfirmacao {
  titulo: string;
  mensagem: string;
  confirmar?: string;
  perigo?: boolean;
}

/** Diálogo genérico de confirmação (exclusões e ações irreversíveis). */
@Component({
  selector: 'app-confirmar',
  imports: [MatDialogModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>{{ dados.titulo }}</h2>
    <mat-dialog-content>{{ dados.mensagem }}</mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button [mat-dialog-close]="false">Cancelar</button>
      <button mat-flat-button [class.botao-perigo]="dados.perigo" [mat-dialog-close]="true">
        {{ dados.confirmar ?? 'Confirmar' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class ConfirmarDialogo {
  protected readonly dados = inject<DadosConfirmacao>(MAT_DIALOG_DATA);
}
