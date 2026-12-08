import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ActivatedRoute, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { SessaoService } from '../core/sessao.service';

export type Area = 'investidor' | 'admin';

interface ItemMenu {
  rota: string;
  rotulo: string;
  icone: string;
  exato?: boolean;
}

export const MENUS: Record<Area, ItemMenu[]> = {
  investidor: [
    { rota: '/inicio', rotulo: 'Visão geral', icone: 'space_dashboard' },
    { rota: '/carteiras', rotulo: 'Carteiras', icone: 'account_balance_wallet' },
    { rota: '/operacoes', rotulo: 'Operações', icone: 'swap_vert' },
    { rota: '/acoes', rotulo: 'Ações', icone: 'candlestick_chart' },
    { rota: '/conta', rotulo: 'Minha conta', icone: 'manage_accounts' },
  ],
  admin: [
    { rota: '/admin', rotulo: 'Painel', icone: 'admin_panel_settings', exato: true },
    { rota: '/admin/usuarios', rotulo: 'Usuários', icone: 'group' },
    { rota: '/admin/corretoras', rotulo: 'Corretoras', icone: 'domain' },
    { rota: '/admin/acoes', rotulo: 'Catálogo de ações', icone: 'query_stats' },
    { rota: '/admin/conta', rotulo: 'Minha conta', icone: 'manage_accounts' },
  ],
};

/** Moldura das áreas logadas: barra lateral + conteúdo. A área vem do `data` da rota. */
@Component({
  selector: 'app-shell',
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatIconModule,
    MatButtonModule,
    MatTooltipModule,
  ],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  protected readonly sessao = inject(SessaoService);
  private readonly rota = inject(ActivatedRoute);

  protected readonly area = toSignal(
    this.rota.data.pipe(map((d) => (d['area'] as Area | undefined) ?? 'investidor')),
    { initialValue: 'investidor' as Area },
  );
  protected readonly menu = computed(() => MENUS[this.area()]);
  protected readonly iniciais = computed(() =>
    (this.sessao.usuario()?.nome ?? '?')
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((p) => p[0].toUpperCase())
      .join(''),
  );
  protected readonly ano = new Date().getFullYear();

  protected sair(): void {
    this.sessao.sair();
  }
}
