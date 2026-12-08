import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Acao,
  AtualizacaoCotacoes,
  Carteira,
  Corretora,
  CorretoraCvm,
  FiltroPagina,
  HistoricoCotacao,
  Mercado,
  Operacao,
  OperacaoRequest,
  Pagina,
  PainelAdmin,
  Papel,
  Posicao,
  ResumoCarteira,
  TipoOperacao,
  Usuario,
} from './modelos';

/** Monta HttpParams ignorando vazios (evita mandar "busca=" ou "mercado=null"). */
export function parametros(filtro: FiltroPagina = {}): HttpParams {
  let p = new HttpParams();
  for (const [chave, valor] of Object.entries(filtro)) {
    if (valor !== undefined && valor !== null && `${valor}`.trim() !== '') {
      p = p.set(chave, `${valor}`.trim());
    }
  }
  return p;
}

/** Cliente da API REST. Um método por endpoint do backend. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // ---------------- Ações
  acoes(filtro: FiltroPagina & { busca?: string; mercado?: Mercado | '' } = {}) {
    return this.http.get<Pagina<Acao>>('/api/acoes', { params: parametros(filtro) });
  }
  acao(id: number) {
    return this.http.get<Acao>(`/api/acoes/${id}`);
  }
  consultarTicker(ticker: string, mercado?: Mercado) {
    return this.http.get<Acao>(`/api/acoes/ticker/${encodeURIComponent(ticker.trim())}`, {
      params: parametros({ mercado }),
    });
  }
  historicoAcao(id: number, filtro: FiltroPagina = { size: 100 }) {
    return this.http.get<Pagina<HistoricoCotacao>>(`/api/acoes/${id}/historico`, {
      params: parametros(filtro),
    });
  }
  cadastrarAcao(ticker: string, mercado: Mercado) {
    return this.http.post<Acao>('/api/acoes', { ticker: ticker.trim().toUpperCase(), mercado });
  }
  atualizarCotacao(id: number) {
    return this.http.post<Acao>(`/api/acoes/${id}/cotacao`, null);
  }
  atualizarTodasCotacoes() {
    return this.http.post<AtualizacaoCotacoes>('/api/acoes/atualizar-cotacoes', null);
  }
  excluirAcao(id: number) {
    return this.http.delete<void>(`/api/acoes/${id}`);
  }

  // ---------------- Corretoras
  corretoras(filtro: FiltroPagina & { busca?: string } = {}) {
    return this.http.get<Pagina<Corretora>>('/api/corretoras', { params: parametros(filtro) });
  }
  consultarCnpj(cnpj: string) {
    return this.http.get<Corretora>(`/api/corretoras/cnpj/${cnpj.replace(/\D/g, '')}`);
  }
  buscarNaCvm(busca: string): Observable<CorretoraCvm[]> {
    return this.http.get<CorretoraCvm[]>('/api/corretoras/cvm', { params: parametros({ busca }) });
  }
  cadastrarCorretora(cnpj: string) {
    return this.http.post<Corretora>('/api/corretoras', { cnpj: cnpj.replace(/\D/g, '') });
  }
  excluirCorretora(id: number) {
    return this.http.delete<void>(`/api/corretoras/${id}`);
  }

  // ---------------- Carteiras
  carteiras(filtro: FiltroPagina = { size: 100 }) {
    return this.http.get<Pagina<Carteira>>('/api/carteiras', { params: parametros(filtro) });
  }
  carteira(id: number) {
    return this.http.get<Carteira>(`/api/carteiras/${id}`);
  }
  criarCarteira(nome: string, corretoraId: number) {
    return this.http.post<Carteira>('/api/carteiras', { nome, corretoraId });
  }
  renomearCarteira(id: number, nome: string) {
    return this.http.put<Carteira>(`/api/carteiras/${id}`, { nome });
  }
  excluirCarteira(id: number) {
    return this.http.delete<void>(`/api/carteiras/${id}`);
  }
  posicoes(id: number) {
    return this.http.get<Pagina<Posicao>>(`/api/carteiras/${id}/acoes`, {
      params: parametros({ size: 100 }),
    });
  }
  resumo(id: number) {
    return this.http.get<ResumoCarteira>(`/api/carteiras/${id}/resumo`);
  }
  carteirasDoUsuario(usuarioId: number) {
    return this.http.get<Pagina<Carteira>>(`/api/usuarios/${usuarioId}/carteiras`, {
      params: parametros({ size: 100 }),
    });
  }

  // ---------------- Operações
  comprar(req: OperacaoRequest) {
    return this.http.post<Operacao>('/api/operacoes/compras', req);
  }
  vender(req: OperacaoRequest) {
    return this.http.post<Operacao>('/api/operacoes/vendas', req);
  }
  operacoes(filtro: FiltroPagina & { tipo?: TipoOperacao | '' } = {}) {
    return this.http.get<Pagina<Operacao>>('/api/operacoes', { params: parametros(filtro) });
  }
  historicoCarteira(carteiraId: number, filtro: FiltroPagina = { size: 50 }) {
    return this.http.get<Pagina<Operacao>>(`/api/operacoes/carteiras/${carteiraId}`, {
      params: parametros(filtro),
    });
  }

  // ---------------- Administração
  painelAdmin() {
    return this.http.get<PainelAdmin>('/api/admin/painel');
  }
  usuarios(filtro: FiltroPagina & { busca?: string } = {}) {
    return this.http.get<Pagina<Usuario>>('/api/usuarios', { params: parametros(filtro) });
  }
  criarUsuario(dados: { nome: string; email: string; senha: string; papel: Papel }) {
    return this.http.post<Usuario>('/api/usuarios', dados);
  }
  atualizarUsuario(id: number, dados: { nome: string; email: string; ativo: boolean }) {
    return this.http.put<Usuario>(`/api/usuarios/${id}`, dados);
  }
  definirSenha(id: number, novaSenha: string) {
    return this.http.put<void>(`/api/usuarios/${id}/senha`, { novaSenha });
  }
  alterarPapel(id: number, papel: Papel) {
    return this.http.put<Usuario>(`/api/usuarios/${id}/papel`, { papel });
  }
}
