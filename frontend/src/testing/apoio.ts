import { Provider } from '@angular/core';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { ApiService } from '../app/core/api.service';
import {
  Acao,
  Carteira,
  Corretora,
  CorretoraCvm,
  Operacao,
  Pagina,
  Posicao,
  ResumoCarteira,
  SessaoUsuario,
  Usuario,
} from '../app/core/modelos';

export function pagina<T>(content: T[], total = content.length): Pagina<T> {
  return { content, page: { size: 20, number: 0, totalElements: total, totalPages: 1 } };
}

export function sessaoSalva(
  papel: 'ADMIN' | 'USER',
  extra: Partial<SessaoUsuario> = {},
): SessaoUsuario {
  const s: SessaoUsuario = {
    token: 'tok-' + papel,
    expiraEmMs: Date.now() + 3_600_000,
    papel,
    nome: papel === 'ADMIN' ? 'Ana Admin' : 'Ivo Investidor',
    email: papel === 'ADMIN' ? 'admin@vertice.local' : 'investidor@vertice.local',
    ...extra,
  };
  sessionStorage.setItem('vertice.sessao', JSON.stringify(s));
  return s;
}

export const ACAO: Acao = {
  id: 1,
  ticker: 'PETR4',
  nomeEmpresa: 'Petrobras',
  mercado: 'BRASIL',
  moeda: 'BRL',
  cotacaoAtual: 38.5,
  cotacaoEm: '2026-12-04T13:00:00Z',
  fonteCotacao: 'BRAPI',
  cotacaoEmBrl: 38.5,
  taxaUsdBrl: null,
  taxaUsdBrlEm: null,
  criadoEm: '2026-12-01T10:00:00Z',
  atualizadoEm: '2026-12-04T13:00:00Z',
};

export const ACAO_EUA: Acao = {
  ...ACAO,
  id: 2,
  ticker: 'AAPL',
  nomeEmpresa: 'Apple Inc.',
  mercado: 'EUA',
  moeda: 'USD',
  cotacaoAtual: 200,
  cotacaoEmBrl: 1140,
  taxaUsdBrl: 5.7,
  fonteCotacao: 'SIMULADO',
};

export const CORRETORA: Corretora = {
  id: 7,
  cnpj: '02332886000104',
  razaoSocial: 'XP INVESTIMENTOS CCTVM S.A.',
  nomeFantasia: 'XP',
  email: 'contato@xp.com',
  telefone: '11 0000-0000',
  cep: '04543-907',
  logradouro: 'Av. Faria Lima',
  numero: '3600',
  complemento: null,
  bairro: 'Itaim Bibi',
  cidade: 'São Paulo',
  uf: 'SP',
  situacaoCadastral: 'ATIVA',
  codigoCvm: '3247',
  situacaoCvm: 'EM FUNCIONAMENTO NORMAL',
  validadaCvmEm: '2026-12-01T10:00:00Z',
  criadoEm: '2026-12-01T10:00:00Z',
  atualizadoEm: '2026-12-01T10:00:00Z',
};

export const CVM: CorretoraCvm = {
  cnpj: '43815158000122',
  razaoSocial: 'BTG PACTUAL CTVM S.A.',
  nomeFantasia: 'BTG',
  codigoCvm: '1234',
  situacao: 'EM FUNCIONAMENTO NORMAL',
  cidade: 'São Paulo',
  uf: 'SP',
  cadastrada: false,
};

export const CARTEIRA: Carteira = {
  id: 10,
  nome: 'Longo Prazo',
  usuarioId: 2,
  corretoraId: 7,
  corretoraNome: 'XP',
  criadoEm: '2026-12-01T10:00:00Z',
  atualizadoEm: '2026-12-01T10:00:00Z',
};

export const RESUMO: ResumoCarteira = {
  carteiraId: 10,
  nome: 'Longo Prazo',
  corretoraNome: 'XP',
  quantidadeAtivos: 2,
  resumosPorMoeda: [
    {
      moeda: 'BRL',
      valorAtual: 3850,
      valorInvestidoAtual: 3500,
      valorTotalComprado: 3500,
      valorTotalVendido: 0,
      lucroRealizado: 0,
      lucroNaoRealizado: 350,
      lucroTotal: 350,
    },
  ],
  patrimonioTotalBrl: 4990,
  lucroTotalBrl: 410,
  taxaUsdBrl: 5.7,
  fonteTaxa: 'PTAX_BCB',
};

export const POSICAO: Posicao = {
  carteiraId: 10,
  acaoId: 1,
  ticker: 'PETR4',
  nomeEmpresa: 'Petrobras',
  mercado: 'BRASIL',
  moeda: 'BRL',
  quantidade: 100,
  cotacaoAtual: 38.5,
  cotacaoEm: '2026-12-04T13:00:00Z',
  precoMedio: 35,
  valorInvestidoAtual: 3500,
  valorAtual: 3850,
  valorAtualEmBrl: 3850,
  taxaUsdBrl: null,
  valorTotalComprado: 3500,
  valorTotalVendido: 0,
  precoMedioVenda: null,
  lucroRealizado: 0,
  lucroNaoRealizado: 350,
  lucroTotal: 350,
  rentabilidadePercentual: 10,
};

export const POSICAO_EUA: Posicao = {
  ...POSICAO,
  acaoId: 2,
  ticker: 'AAPL',
  nomeEmpresa: 'Apple',
  mercado: 'EUA',
  moeda: 'USD',
  quantidade: 1,
  valorAtual: 200,
  valorAtualEmBrl: 1140,
  lucroNaoRealizado: -5,
  rentabilidadePercentual: -2.4,
};

export const OPERACAO: Operacao = {
  id: 50,
  carteiraId: 10,
  carteiraNome: 'Longo Prazo',
  acaoId: 1,
  ticker: 'PETR4',
  nomeEmpresa: 'Petrobras',
  mercado: 'BRASIL',
  moeda: 'BRL',
  tipo: 'COMPRA',
  quantidade: 100,
  precoUnitario: 35,
  valorBruto: 3500,
  corretagem: 5,
  impostos: 1,
  outrosCustos: 0,
  valorLiquido: 3506,
  precoMedioCompra: 35.06,
  resultadoVenda: null,
  executadaEm: '2026-11-01T13:00:00Z',
  criadoEm: '2026-11-01T13:00:00Z',
};

export const VENDA: Operacao = {
  ...OPERACAO,
  id: 51,
  tipo: 'VENDA',
  quantidade: 10,
  resultadoVenda: 30,
  mercado: 'EUA',
  moeda: 'USD',
};

export const USUARIO: Usuario = {
  id: 2,
  nome: 'Ivo Investidor',
  email: 'investidor@vertice.local',
  papel: 'USER',
  ativo: true,
  criadoEm: '2026-12-01T10:00:00Z',
  atualizadoEm: '2026-12-01T10:00:00Z',
};

export const ADMIN: Usuario = {
  ...USUARIO,
  id: 1,
  nome: 'Ana Admin',
  email: 'admin@vertice.local',
  papel: 'ADMIN',
};

export type ApiFalsa = { [K in keyof ApiService]: ReturnType<typeof vi.fn> };

/** ApiService com todos os métodos simulados; cada teste ajusta o que precisa. */
export function apiFalsa(): ApiFalsa {
  return {
    acoes: vi.fn(() => of(pagina([ACAO, ACAO_EUA]))),
    acao: vi.fn(() => of(ACAO)),
    consultarTicker: vi.fn(() => of({ ...ACAO, id: null, ticker: 'ITSA4', nomeEmpresa: 'Itaúsa' })),
    historicoAcao: vi.fn(() =>
      of(
        pagina([
          { id: 3, preco: 40, fonte: 'BRAPI', registradoEm: '2026-12-04T13:00:00Z' },
          { id: 2, preco: 30, fonte: 'BRAPI', registradoEm: '2026-12-03T13:00:00Z' },
          { id: 1, preco: 32, fonte: 'BRAPI', registradoEm: '2026-12-02T13:00:00Z' },
        ]),
      ),
    ),
    cadastrarAcao: vi.fn(() => of({ ...ACAO, id: 99, ticker: 'ITSA4' })),
    atualizarCotacao: vi.fn(() => of({ ...ACAO, cotacaoAtual: 39 })),
    atualizarTodasCotacoes: vi.fn(() =>
      of({ total: 2, atualizadas: 2, falhas: 0, dataHora: '2026-12-07T10:00:00Z' }),
    ),
    excluirAcao: vi.fn(() => of(undefined)),
    corretoras: vi.fn(() => of(pagina([CORRETORA]))),
    consultarCnpj: vi.fn(() => of({ ...CORRETORA, id: null })),
    buscarNaCvm: vi.fn(() => of([CVM, { ...CVM, cnpj: '02332886000104', cadastrada: true }])),
    cadastrarCorretora: vi.fn(() => of({ ...CORRETORA, cnpj: CVM.cnpj, nomeFantasia: 'BTG' })),
    excluirCorretora: vi.fn(() => of(undefined)),
    carteiras: vi.fn(() => of(pagina([CARTEIRA]))),
    carteira: vi.fn(() => of(CARTEIRA)),
    criarCarteira: vi.fn(() => of({ ...CARTEIRA, id: 11, nome: 'Dividendos' })),
    renomearCarteira: vi.fn(() => of({ ...CARTEIRA, nome: 'Novo nome' })),
    excluirCarteira: vi.fn(() => of(undefined)),
    posicoes: vi.fn(() => of(pagina([POSICAO, POSICAO_EUA]))),
    resumo: vi.fn(() => of(RESUMO)),
    carteirasDoUsuario: vi.fn(() => of(pagina([CARTEIRA]))),
    comprar: vi.fn(() => of(OPERACAO)),
    vender: vi.fn(() => of(VENDA)),
    operacoes: vi.fn(() => of(pagina([OPERACAO, VENDA], 2))),
    historicoCarteira: vi.fn(() => of(pagina([VENDA, OPERACAO]))),
    painelAdmin: vi.fn(() =>
      of({
        usuarios: 3,
        administradoresAtivos: 1,
        investidoresAtivos: 2,
        acoes: 8,
        corretoras: 3,
        carteiras: 2,
        operacoes: 9,
      }),
    ),
    usuarios: vi.fn(() => of(pagina([ADMIN, USUARIO]))),
    criarUsuario: vi.fn(() => of(USUARIO)),
    atualizarUsuario: vi.fn(() => of(USUARIO)),
    definirSenha: vi.fn(() => of(undefined)),
    alterarPapel: vi.fn(() => of({ ...USUARIO, papel: 'ADMIN' })),
  } as ApiFalsa;
}

export function proverApi(api: ApiFalsa): Provider {
  return { provide: ApiService, useValue: api };
}

/** MatDialog falso: afterClosed devolve o valor escolhido. */
export function dialogoFalso(resultado: unknown = true) {
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  return {
    open: vi.fn((_tipo: unknown, _config?: any): any => ({ afterClosed: () => of(resultado) })),
  };
}

export function texto(el: HTMLElement): string {
  return (el.textContent ?? '').replace(/\s+/g, ' ');
}
