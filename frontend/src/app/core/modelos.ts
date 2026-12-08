/** Tipos espelhando os DTOs da API Vértice Invest (backend Spring Boot). */

export type Papel = 'ADMIN' | 'USER';
export type Mercado = 'BRASIL' | 'EUA';
export type Moeda = 'BRL' | 'USD';
export type TipoOperacao = 'COMPRA' | 'VENDA';

export interface Pagina<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}

export interface TokenResponse {
  token: string;
  tipo: string;
  expiraEm: number; // duração em segundos
  papel: Papel;
  nome: string;
}

export interface Me {
  id: number;
  nome: string;
  email: string;
  papel: Papel;
}

export interface SessaoUsuario {
  token: string;
  expiraEmMs: number; // instante absoluto (epoch em ms)
  papel: Papel;
  nome: string;
  email: string;
}

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  papel: Papel;
  ativo: boolean;
  criadoEm: string;
  atualizadoEm: string;
}

export interface Acao {
  id: number | null;
  ticker: string;
  nomeEmpresa: string;
  mercado: Mercado;
  moeda: Moeda;
  cotacaoAtual: number | null;
  cotacaoEm: string | null;
  fonteCotacao: string | null;
  cotacaoEmBrl: number | null;
  taxaUsdBrl: number | null;
  taxaUsdBrlEm: string | null;
  criadoEm: string | null;
  atualizadoEm: string | null;
}

export interface HistoricoCotacao {
  id: number;
  preco: number;
  fonte: string;
  registradoEm: string;
}

export interface AtualizacaoCotacoes {
  total: number;
  atualizadas: number;
  falhas: number;
  dataHora: string;
}

export interface Corretora {
  id: number | null;
  cnpj: string;
  razaoSocial: string;
  nomeFantasia: string | null;
  email: string | null;
  telefone: string | null;
  cep: string | null;
  logradouro: string | null;
  numero: string | null;
  complemento: string | null;
  bairro: string | null;
  cidade: string | null;
  uf: string | null;
  situacaoCadastral: string | null;
  codigoCvm: string | null;
  situacaoCvm: string | null;
  validadaCvmEm: string | null;
  criadoEm: string | null;
  atualizadoEm: string | null;
}

export interface CorretoraCvm {
  cnpj: string;
  razaoSocial: string;
  nomeFantasia: string | null;
  codigoCvm: string | null;
  situacao: string | null;
  cidade: string | null;
  uf: string | null;
  cadastrada: boolean;
}

export interface Carteira {
  id: number;
  nome: string;
  usuarioId: number;
  corretoraId: number;
  corretoraNome: string;
  criadoEm: string;
  atualizadoEm: string;
}

export interface Posicao {
  carteiraId: number;
  acaoId: number;
  ticker: string;
  nomeEmpresa: string;
  mercado: Mercado;
  moeda: Moeda;
  quantidade: number;
  cotacaoAtual: number | null;
  cotacaoEm: string | null;
  precoMedio: number;
  valorInvestidoAtual: number;
  valorAtual: number | null;
  valorAtualEmBrl: number | null;
  taxaUsdBrl: number | null;
  valorTotalComprado: number;
  valorTotalVendido: number;
  precoMedioVenda: number | null;
  lucroRealizado: number;
  lucroNaoRealizado: number | null;
  lucroTotal: number | null;
  rentabilidadePercentual: number | null;
}

export interface ResumoMoeda {
  moeda: Moeda;
  valorAtual: number;
  valorInvestidoAtual: number;
  valorTotalComprado: number;
  valorTotalVendido: number;
  lucroRealizado: number;
  lucroNaoRealizado: number;
  lucroTotal: number;
}

export interface ResumoCarteira {
  carteiraId: number;
  nome: string;
  corretoraNome: string;
  quantidadeAtivos: number;
  resumosPorMoeda: ResumoMoeda[];
  patrimonioTotalBrl: number;
  lucroTotalBrl: number;
  taxaUsdBrl: number | null;
  fonteTaxa: string | null;
}

export interface Operacao {
  id: number;
  carteiraId: number;
  carteiraNome: string;
  acaoId: number;
  ticker: string;
  nomeEmpresa: string;
  mercado: Mercado;
  moeda: Moeda;
  tipo: TipoOperacao;
  quantidade: number;
  precoUnitario: number;
  valorBruto: number;
  corretagem: number;
  impostos: number;
  outrosCustos: number;
  valorLiquido: number;
  precoMedioCompra: number | null;
  resultadoVenda: number | null;
  executadaEm: string;
  criadoEm: string;
}

export interface OperacaoRequest {
  carteiraId: number;
  acaoId: number;
  quantidade: number;
  precoUnitario?: number | null;
  corretagem?: number | null;
  impostos?: number | null;
  outrosCustos?: number | null;
  executadaEm?: string | null;
}

export interface PainelAdmin {
  usuarios: number;
  administradoresAtivos: number;
  investidoresAtivos: number;
  acoes: number;
  corretoras: number;
  carteiras: number;
  operacoes: number;
}

export interface FiltroPagina {
  page?: number;
  size?: number;
  sort?: string;
  [chave: string]: string | number | undefined | null;
}
