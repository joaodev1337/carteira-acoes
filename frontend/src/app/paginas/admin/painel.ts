import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { AtualizacaoCotacoes, PainelAdmin } from '../../core/modelos';
import { Cabecalho, Kpi } from '../../shared/componentes';

/** Painel do administrador: números da plataforma e atalhos de manutenção. */
@Component({
  selector: 'app-painel-admin',
  imports: [RouterLink, DatePipe, MatButtonModule, MatIconModule, Cabecalho, Kpi],
  styles: `
    .atalhos {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
      gap: 14px;
    }
    .atalho {
      display: flex;
      gap: 14px;
      align-items: flex-start;
      text-decoration: none;
      color: inherit;
      border: 1px solid var(--cor-borda);
      border-radius: 12px;
      padding: 16px;
      background: #fff;
      transition: border-color 0.15s;
    }
    .atalho:hover {
      border-color: var(--cor-ambar);
    }
    .atalho mat-icon {
      color: var(--cor-ambar);
    }
    .atalho strong {
      display: block;
      margin-bottom: 2px;
    }
    .atalho span {
      color: var(--cor-suave);
      font-size: 0.85rem;
    }
    .resultado {
      margin-top: 12px;
      font-size: 0.9rem;
    }
  `,
  template: `
    <app-cabecalho
      titulo="Painel administrativo"
      sobretitulo="Administração"
      subtitulo="Visão da plataforma inteira. Somente administradores acessam esta área."
    >
      <button mat-flat-button (click)="atualizarCotacoes()" [disabled]="atualizando()">
        <mat-icon>sync</mat-icon>
        {{ atualizando() ? 'Atualizando…' : 'Atualizar todas as cotações' }}
      </button>
    </app-cabecalho>

    @if (painel(); as p) {
      <section class="grade grade-kpi">
        <app-kpi
          rotulo="Usuários"
          icone="group"
          [valor]="'' + p.usuarios"
          [detalhe]="p.investidoresAtivos + ' investidores ativos'"
        />
        <app-kpi
          rotulo="Administradores"
          icone="admin_panel_settings"
          [valor]="'' + p.administradoresAtivos"
          detalhe="ativos"
        />
        <app-kpi rotulo="Ações no catálogo" icone="query_stats" [valor]="'' + p.acoes" />
        <app-kpi
          rotulo="Corretoras"
          icone="domain"
          [valor]="'' + p.corretoras"
          detalhe="validadas na CVM"
        />
        <app-kpi rotulo="Carteiras" icone="account_balance_wallet" [valor]="'' + p.carteiras" />
        <app-kpi rotulo="Operações" icone="swap_vert" [valor]="'' + p.operacoes" />
      </section>
    }

    @if (ultimaAtualizacao(); as u) {
      <section class="cartao resultado" style="margin-bottom: 18px" role="status">
        Cotações atualizadas em {{ u.dataHora | date: 'dd/MM/yyyy HH:mm' }}:
        <strong class="positivo">{{ u.atualizadas }}</strong> de {{ u.total }} atualizadas,
        <strong [class.negativo]="u.falhas > 0">{{ u.falhas }}</strong> falha(s).
      </section>
    }

    <section class="cartao">
      <h2>Gerenciar</h2>
      <div class="atalhos">
        <a class="atalho" routerLink="/admin/usuarios">
          <mat-icon>group</mat-icon>
          <div>
            <strong>Usuários</strong
            ><span>Criar contas, ativar/desativar, trocar perfil e redefinir senha.</span>
          </div>
        </a>
        <a class="atalho" routerLink="/admin/corretoras">
          <mat-icon>domain</mat-icon>
          <div>
            <strong>Corretoras</strong
            ><span>Buscar na CVM, consultar CNPJ na Receita e cadastrar.</span>
          </div>
        </a>
        <a class="atalho" routerLink="/admin/acoes">
          <mat-icon>query_stats</mat-icon>
          <div>
            <strong>Catálogo de ações</strong
            ><span>Cadastrar tickers da B3 e dos EUA e atualizar cotações.</span>
          </div>
        </a>
        <a class="atalho" href="/swagger-ui/index.html" target="_blank" rel="noopener">
          <mat-icon>api</mat-icon>
          <div>
            <strong>Documentação da API</strong><span>Swagger/OpenAPI de todos os endpoints.</span>
          </div>
        </a>
      </div>
    </section>
  `,
})
export class PainelAdminPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);

  protected readonly painel = signal<PainelAdmin | null>(null);
  protected readonly atualizando = signal(false);
  protected readonly ultimaAtualizacao = signal<AtualizacaoCotacoes | null>(null);

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.api.painelAdmin().subscribe({
      next: (p) => this.painel.set(p),
      error: (e: unknown) => this.avisos.erro(e),
    });
  }

  protected atualizarCotacoes(): void {
    this.atualizando.set(true);
    this.api.atualizarTodasCotacoes().subscribe({
      next: (r) => {
        this.atualizando.set(false);
        this.ultimaAtualizacao.set(r);
        this.avisos.sucesso(`${r.atualizadas}/${r.total} cotações atualizadas.`);
      },
      error: (e: unknown) => {
        this.atualizando.set(false);
        this.avisos.erro(e);
      },
    });
  }
}
