import { Pipe, PipeTransform } from '@angular/core';
import { Moeda } from '../core/modelos';

const formatadores = new Map<string, Intl.NumberFormat>();

function formatador(chave: string, opcoes: Intl.NumberFormatOptions): Intl.NumberFormat {
  let f = formatadores.get(chave);
  if (!f) {
    f = new Intl.NumberFormat('pt-BR', opcoes);
    formatadores.set(chave, f);
  }
  return f;
}

export function dinheiro(valor: number | null | undefined, moeda: Moeda | string = 'BRL'): string {
  if (valor === null || valor === undefined || Number.isNaN(Number(valor))) {
    return '—';
  }
  return formatador(`m-${moeda}`, { style: 'currency', currency: moeda }).format(Number(valor));
}

export function numero(valor: number | null | undefined, casas = 0, max = 4): string {
  if (valor === null || valor === undefined) {
    return '—';
  }
  return formatador(`n-${casas}-${max}`, {
    minimumFractionDigits: casas,
    maximumFractionDigits: Math.max(casas, max),
  }).format(Number(valor));
}

export function percentual(valor: number | null | undefined): string {
  if (valor === null || valor === undefined) {
    return '—';
  }
  const sinal = valor > 0 ? '+' : '';
  return `${sinal}${formatador('p', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(Number(valor))}%`;
}

/** Classe CSS para lucro (verde), prejuízo (vermelho) ou neutro. */
export function tom(valor: number | null | undefined): 'positivo' | 'negativo' | 'neutro' {
  if (!valor) {
    return 'neutro';
  }
  return valor > 0 ? 'positivo' : 'negativo';
}

export function formatarCnpj(cnpj: string | null | undefined): string {
  const d = (cnpj ?? '').replace(/\D/g, '');
  return d.length === 14
    ? `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8, 12)}-${d.slice(12)}`
    : (cnpj ?? '');
}

@Pipe({ name: 'dinheiro' })
export class DinheiroPipe implements PipeTransform {
  transform(valor: number | null | undefined, moeda: Moeda | string = 'BRL'): string {
    return dinheiro(valor, moeda);
  }
}

@Pipe({ name: 'numero' })
export class NumeroPipe implements PipeTransform {
  transform(valor: number | null | undefined, casas = 0, max = 4): string {
    return numero(valor, casas, max);
  }
}

@Pipe({ name: 'percentual' })
export class PercentualPipe implements PipeTransform {
  transform(valor: number | null | undefined): string {
    return percentual(valor);
  }
}

@Pipe({ name: 'cnpj' })
export class CnpjPipe implements PipeTransform {
  transform(valor: string | null | undefined): string {
    return formatarCnpj(valor);
  }
}

export const FORMATOS = [DinheiroPipe, NumeroPipe, PercentualPipe, CnpjPipe] as const;
