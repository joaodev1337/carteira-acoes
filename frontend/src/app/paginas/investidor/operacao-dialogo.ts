import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ApiService } from '../../core/api.service';
import { mensagemDeErro } from '../../core/avisos.service';
import { Acao, OperacaoRequest, Posicao, TipoOperacao } from '../../core/modelos';
import { DinheiroPipe, NumeroPipe } from '../../shared/formatos';

export interface DadosOperacao {
  tipo: TipoOperacao;
  carteiraId: number;
  carteiraNome: string;
  /** Na venda, só as ações que a carteira tem. */
  posicoes: Posicao[];
  acaoIdInicial?: number;
}

/** Diálogo de compra/venda. Preço em branco = usa a cotação atual (como o backend). */
@Component({
  selector: 'app-operacao-dialogo',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    DinheiroPipe,
    NumeroPipe,
  ],
  styles: `
    .resumo-op {
      background: var(--cor-marca-clara);
      border-radius: 10px;
      padding: 10px 14px;
      display: flex;
      justify-content: space-between;
      margin-top: 4px;
    }
    .erro-op {
      color: var(--cor-negativo);
      margin: 8px 0 0;
    }
    form {
      padding-top: 6px;
    }
  `,
  template: `
    <h2 mat-dialog-title>
      {{ dados.tipo === 'COMPRA' ? 'Registrar compra' : 'Registrar venda' }} ·
      {{ dados.carteiraNome }}
    </h2>
    <mat-dialog-content>
      <form class="formulario" [formGroup]="form" id="form-operacao" (ngSubmit)="confirmar()">
        <mat-form-field class="largo">
          <mat-label>Ação</mat-label>
          <mat-select formControlName="acaoId">
            @for (a of opcoes(); track a.id) {
              <mat-option [value]="a.id">{{ a.ticker }} — {{ a.nome }}</mat-option>
            }
          </mat-select>
          @if (acaoSelecionada(); as a) {
            <mat-hint>
              Cotação atual: {{ a.cotacao | dinheiro: a.moeda }}
              @if (dados.tipo === 'VENDA') {
                · em carteira: {{ a.disponivel | numero }}
              }
            </mat-hint>
          }
        </mat-form-field>
        <mat-form-field>
          <mat-label>Quantidade</mat-label>
          <input matInput type="number" min="0.0001" step="1" formControlName="quantidade" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Preço unitário (opcional)</mat-label>
          <input matInput type="number" min="0" step="0.01" formControlName="precoUnitario" />
          <mat-hint>Em branco = cotação atual</mat-hint>
        </mat-form-field>
        <mat-form-field>
          <mat-label>Corretagem</mat-label>
          <input matInput type="number" min="0" step="0.01" formControlName="corretagem" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Impostos / emolumentos</mat-label>
          <input matInput type="number" min="0" step="0.01" formControlName="impostos" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Outros custos</mat-label>
          <input matInput type="number" min="0" step="0.01" formControlName="outrosCustos" />
        </mat-form-field>
        <mat-form-field>
          <mat-label>Data da operação</mat-label>
          <input matInput type="date" formControlName="data" [max]="hoje" />
        </mat-form-field>
      </form>
      @if (acaoSelecionada(); as a) {
        <div class="resumo-op">
          <span>Valor estimado (sem custos)</span>
          <strong>{{ estimado() | dinheiro: a.moeda }}</strong>
        </div>
      }
      @if (erro()) {
        <p class="erro-op" role="alert">{{ erro() }}</p>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button mat-dialog-close type="button">Cancelar</button>
      <button
        mat-flat-button
        type="submit"
        form="form-operacao"
        [class.botao-perigo]="dados.tipo === 'VENDA'"
        [disabled]="form.invalid || enviando()"
      >
        {{ dados.tipo === 'COMPRA' ? 'Comprar' : 'Vender' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class OperacaoDialogo {
  protected readonly dados = inject<DadosOperacao>(MAT_DIALOG_DATA);
  private readonly ref = inject(MatDialogRef<OperacaoDialogo>);
  private readonly api = inject(ApiService);

  protected readonly hoje = new Date().toISOString().slice(0, 10);
  protected readonly enviando = signal(false);
  protected readonly erro = signal<string | null>(null);
  private readonly catalogo = signal<Acao[]>([]);

  protected readonly form = inject(NonNullableFormBuilder).group({
    acaoId: [this.dados.acaoIdInicial ?? 0, [Validators.required, Validators.min(1)]],
    quantidade: [1, [Validators.required, Validators.min(0.0001)]],
    precoUnitario: [null as number | null, Validators.min(0.0001)],
    corretagem: [null as number | null, Validators.min(0)],
    impostos: [null as number | null, Validators.min(0)],
    outrosCustos: [null as number | null, Validators.min(0)],
    data: [this.hoje],
  });

  private readonly valores = toSignal(this.form.valueChanges, {
    initialValue: this.form.getRawValue(),
  });

  protected readonly opcoes = computed(() =>
    this.dados.tipo === 'VENDA'
      ? this.dados.posicoes
          .filter((p) => p.quantidade > 0)
          .map((p) => ({
            id: p.acaoId,
            ticker: p.ticker,
            nome: p.nomeEmpresa,
            cotacao: p.cotacaoAtual,
            moeda: p.moeda,
            disponivel: p.quantidade,
          }))
      : this.catalogo().map((a) => ({
          id: a.id as number,
          ticker: a.ticker,
          nome: a.nomeEmpresa,
          cotacao: a.cotacaoAtual,
          moeda: a.moeda,
          disponivel: 0,
        })),
  );
  protected readonly acaoSelecionada = computed(
    () => this.opcoes().find((o) => o.id === this.valores().acaoId) ?? null,
  );
  protected readonly estimado = computed(() => {
    const v = this.valores();
    const preco = v.precoUnitario || this.acaoSelecionada()?.cotacao || 0;
    return Number(v.quantidade || 0) * Number(preco);
  });

  constructor() {
    if (this.dados.tipo === 'COMPRA') {
      this.api.acoes({ size: 100 }).subscribe({
        next: (p) => this.catalogo.set(p.content),
        error: (e: unknown) => this.erro.set(mensagemDeErro(e)),
      });
    }
  }

  /** Converte o formulário no corpo esperado pela API. */
  montarPedido(): OperacaoRequest {
    const v = this.form.getRawValue();
    const data =
      v.data && v.data !== this.hoje ? new Date(`${v.data}T12:00:00`).toISOString() : null;
    return {
      carteiraId: this.dados.carteiraId,
      acaoId: v.acaoId,
      quantidade: Number(v.quantidade),
      precoUnitario: v.precoUnitario || null,
      corretagem: v.corretagem ?? null,
      impostos: v.impostos ?? null,
      outrosCustos: v.outrosCustos ?? null,
      executadaEm: data,
    };
  }

  protected confirmar(): void {
    if (this.form.invalid) {
      return;
    }
    const pedido = this.montarPedido();
    this.enviando.set(true);
    this.erro.set(null);
    const chamada =
      this.dados.tipo === 'COMPRA' ? this.api.comprar(pedido) : this.api.vender(pedido);
    chamada.subscribe({
      next: (op) => this.ref.close(op),
      error: (e: unknown) => {
        this.enviando.set(false);
        this.erro.set(mensagemDeErro(e));
      },
    });
  }
}
