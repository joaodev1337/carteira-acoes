import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA } from '@angular/material/dialog';
import { texto } from '../../testing/apoio';
import { Cabecalho, ConfirmarDialogo, Grafico, Kpi, Vazio } from './componentes';
import {
  CnpjPipe,
  DinheiroPipe,
  NumeroPipe,
  PercentualPipe,
  dinheiro,
  formatarCnpj,
  numero,
  percentual,
  tom,
} from './formatos';

describe('Formatos (pt-BR)', () => {
  it('formata dinheiro em real e dólar e trata vazio', () => {
    expect(dinheiro(1234.5)).toMatch(/R\$\s?1\.234,50/);
    expect(dinheiro(10, 'USD')).toMatch(/US\$\s?10,00/);
    expect(dinheiro(null)).toBe('—');
    expect(dinheiro(undefined)).toBe('—');
    expect(new DinheiroPipe().transform(2)).toMatch(/2,00/);
  });

  it('formata números, percentuais e CNPJ', () => {
    expect(numero(1500)).toBe('1.500');
    expect(numero(0.12345, 2, 2)).toBe('0,12');
    expect(numero(null)).toBe('—');
    expect(new NumeroPipe().transform(3)).toBe('3');
    expect(percentual(12.345)).toBe('+12,35%');
    expect(percentual(-3)).toBe('-3,00%');
    expect(percentual(null)).toBe('—');
    expect(new PercentualPipe().transform(0)).toBe('0,00%');
    expect(formatarCnpj('02332886000104')).toBe('02.332.886/0001-04');
    expect(formatarCnpj('123')).toBe('123');
    expect(formatarCnpj(null)).toBe('');
    expect(new CnpjPipe().transform('43815158000122')).toBe('43.815.158/0001-22');
  });

  it('classifica lucro, prejuízo e neutro', () => {
    expect(tom(5)).toBe('positivo');
    expect(tom(-1)).toBe('negativo');
    expect(tom(0)).toBe('neutro');
    expect(tom(null)).toBe('neutro');
  });
});

@Component({
  imports: [Cabecalho, Kpi, Vazio, Grafico],
  template: `
    <app-cabecalho titulo="Título" subtitulo="Sub" sobretitulo="Sobre"
      ><button>ação</button></app-cabecalho
    >
    <app-kpi rotulo="Lucro" valor="R$ 10" detalhe="det" icone="paid" tom="positivo" />
    <app-vazio titulo="Nada" texto="Sem dados" />
    <app-grafico [series]="[1, 2]" [chart]="{ type: 'donut' }" descricao="Gráfico de teste" />
  `,
})
class Hospedeiro {}

describe('Componentes compartilhados', () => {
  it('renderizam conteúdo e, sem SVG de layout (jsdom), o gráfico vira texto acessível', async () => {
    const f = TestBed.createComponent(Hospedeiro);
    await f.whenStable();
    const el = f.nativeElement as HTMLElement;
    expect(el.querySelector('h1')?.textContent).toBe('Título');
    expect(texto(el)).toContain('Sobre');
    expect(texto(el)).toContain('ação');
    expect(el.querySelector('.kpi.tom-positivo .kpi-valor')?.textContent).toBe('R$ 10');
    expect(texto(el)).toContain('Sem dados');
    expect(el.querySelector('.grafico-indisponivel')?.getAttribute('aria-label')).toBe(
      'Gráfico de teste',
    );
  });

  it('diálogo de confirmação mostra título, mensagem e botão de perigo', async () => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: MAT_DIALOG_DATA,
          useValue: { titulo: 'Excluir', mensagem: 'Tem certeza?', perigo: true },
        },
      ],
    });
    const f = TestBed.createComponent(ConfirmarDialogo);
    await f.whenStable();
    const el = f.nativeElement as HTMLElement;
    expect(texto(el)).toContain('Tem certeza?');
    expect(texto(el)).toContain('Confirmar');
    expect(el.querySelector('.botao-perigo')).not.toBeNull();
  });
});
