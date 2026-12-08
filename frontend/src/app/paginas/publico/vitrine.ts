import { Component } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/** Painel de marca exibido ao lado dos formulários de login e cadastro. */
@Component({
  selector: 'app-vitrine',
  imports: [MatIconModule],
  styleUrl: './vitrine.scss',
  template: `
    <div class="marca">
      <svg viewBox="0 0 32 32" width="34" height="34" aria-hidden="true">
        <path
          d="M4 6 L16 27 L28 6"
          fill="none"
          stroke="currentColor"
          stroke-width="3.4"
          stroke-linejoin="round"
          stroke-linecap="round"
        />
        <circle cx="16" cy="27" r="2.6" fill="currentColor" />
      </svg>
      <strong>Vértice</strong><span>Invest</span>
    </div>
    <div>
      <h2>Seu patrimônio, do primeiro lote ao último centavo.</h2>
      <p>
        Acompanhe ações da B3 e dos EUA em um só lugar: preço médio ponderado, lucro realizado e não
        realizado, e tudo convertido para real pela PTAX do Banco Central.
      </p>
      <ul>
        <li><mat-icon>bolt</mat-icon> Cotações da Brapi e da Twelve Data</li>
        <li><mat-icon>currency_exchange</mat-icon> Câmbio oficial (PTAX/BCB)</li>
        <li><mat-icon>verified</mat-icon> Corretoras validadas na CVM</li>
      </ul>
    </div>
    <p class="credito">Projeto desenvolvido por <strong>João Augusto</strong></p>
    <svg class="linhas" viewBox="0 0 400 200" aria-hidden="true">
      <polyline
        points="0,160 50,140 90,150 140,100 190,115 240,70 290,85 340,40 400,55"
        fill="none"
        stroke="#34d399"
        stroke-width="4"
      />
      <polyline
        points="0,185 60,170 120,175 170,140 230,150 280,120 340,128 400,95"
        fill="none"
        stroke="#fbbf24"
        stroke-width="3"
      />
    </svg>
  `,
})
export class Vitrine {}
