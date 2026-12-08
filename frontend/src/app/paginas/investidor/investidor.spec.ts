import { HttpErrorResponse } from '@angular/common/http';
import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialog, MatDialogRef } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import {
  ACAO_EUA,
  ApiFalsa,
  CARTEIRA,
  OPERACAO,
  POSICAO,
  POSICAO_EUA,
  RESUMO,
  apiFalsa,
  dialogoFalso,
  pagina,
  proverApi,
  sessaoSalva,
  texto,
} from '../../../testing/apoio';
import { AvisosService } from '../../core/avisos.service';
import { AcaoDetalhePagina } from './acao-detalhe';
import { AcoesPagina } from './acoes';
import { CarteiraDetalhePagina } from './carteira-detalhe';
import { CarteirasPagina } from './carteiras';
import { InicioPagina } from './inicio';
import { OperacaoDialogo } from './operacao-dialogo';
import { OperacoesPagina } from './operacoes';
import { ContaPagina } from '../comum/conta';
import { SessaoService } from '../../core/sessao.service';

type Qualquer = Record<string, any>; // eslint-disable-line @typescript-eslint/no-explicit-any
const falha = () =>
  throwError(() => new HttpErrorResponse({ status: 500, error: { detail: 'falhou' } }));

afterEach(() => vi.useRealTimers());

let api: ApiFalsa;
let avisos: {
  sucesso: ReturnType<typeof vi.fn>;
  erro: ReturnType<typeof vi.fn>;
  alerta: ReturnType<typeof vi.fn>;
};
let dialogo: ReturnType<typeof dialogoFalso>;

function configurar(extra: unknown[] = []) {
  api = apiFalsa();
  avisos = { sucesso: vi.fn(), erro: vi.fn(), alerta: vi.fn() };
  dialogo = dialogoFalso(true);
  TestBed.configureTestingModule({
    providers: [
      provideRouter([]),
      proverApi(api),
      { provide: AvisosService, useValue: avisos },
      { provide: MatDialog, useValue: dialogo },
      ...(extra as never[]),
    ],
  });
}

async function criar<T>(
  tipo: Type<T>,
  inputs: Qualquer = {},
): Promise<[ComponentFixture<T>, Qualquer, HTMLElement]> {
  const f = TestBed.createComponent(tipo);
  Object.entries(inputs).forEach(([k, v]) => f.componentRef.setInput(k, v));
  await f.whenStable();
  return [f, f.componentInstance as unknown as Qualquer, f.nativeElement as HTMLElement];
}

describe('InicioPagina (visão geral)', () => {
  beforeEach(() => {
    sessaoSalva('USER');
    configurar();
  });

  it('soma o patrimônio das carteiras e lista as últimas operações', async () => {
    const [, c, el] = await criar(InicioPagina);
    expect(c['patrimonio']()).toBe(4990);
    expect(c['lucro']()).toBe(410);
    expect(c['ativos']()).toBe(2);
    expect(c['taxa']()).toBe(5.7);
    expect(c['fonteTaxa']()).toBe('PTAX_BCB');
    expect(c['distribuicao']().rotulos).toEqual(['Longo Prazo']);
    expect(texto(el)).toContain('Olá, Ivo!');
    expect(texto(el)).toContain('PTAX venda');
    expect(el.querySelectorAll('.etiqueta.compra').length).toBeGreaterThan(0);
    expect(['Bom dia', 'Boa tarde', 'Boa noite']).toContain(c['saudacao']());
  });

  it('sem carteiras mostra o convite para criar a primeira', async () => {
    api.carteiras.mockReturnValue(of(pagina([])));
    api.operacoes.mockReturnValue(of(pagina([])));
    const [, , el] = await criar(InicioPagina);
    expect(texto(el)).toContain('Você ainda não tem carteiras');
  });

  it('erro da API vira aviso', async () => {
    api.carteiras.mockReturnValue(falha());
    await criar(InicioPagina);
    expect(avisos.erro).toHaveBeenCalled();
  });
});

describe('CarteirasPagina', () => {
  beforeEach(() => configurar());

  it('lista carteiras com resumo e cria uma nova', async () => {
    const [f, c, el] = await criar(CarteirasPagina);
    expect(texto(el)).toContain('Longo Prazo');
    expect(c['formValido']()).toBe(false);
    c['form'].setValue({ nome: ' Dividendos ', corretoraId: 7 });
    expect(c['formValido']()).toBe(true);
    c['salvar']();
    expect(api.criarCarteira).toHaveBeenCalledWith('Dividendos', 7);
    expect(avisos.sucesso).toHaveBeenCalledWith('Carteira "Dividendos" criada.');
    await f.whenStable();
  });

  it('renomeia e exclui (com confirmação)', async () => {
    const [, c] = await criar(CarteirasPagina);
    c['editar'](CARTEIRA);
    expect(c['editando']()).toEqual(CARTEIRA);
    c['form'].controls.nome.setValue('Novo nome');
    c['salvar']();
    expect(api.renomearCarteira).toHaveBeenCalledWith(10, 'Novo nome');
    expect(c['editando']()).toBeNull();
    c['excluir'](CARTEIRA);
    expect(dialogo.open).toHaveBeenCalled();
    expect(api.excluirCarteira).toHaveBeenCalledWith(10);
  });

  it('vazio, salvar inválido e erros', async () => {
    api.carteiras.mockReturnValue(of(pagina([])));
    api.corretoras.mockReturnValue(falha());
    const [, c, el] = await criar(CarteirasPagina);
    expect(texto(el)).toContain('Nenhuma carteira ainda');
    expect(avisos.erro).toHaveBeenCalled();
    c['salvar']();
    expect(api.criarCarteira).not.toHaveBeenCalled();
    api.criarCarteira.mockReturnValue(falha());
    c['form'].setValue({ nome: 'X', corretoraId: 7 });
    c['salvar']();
    expect(avisos.erro).toHaveBeenCalledTimes(2);
    api.carteiras.mockReturnValue(falha());
    c['carregar']();
    expect(avisos.erro).toHaveBeenCalledTimes(3);
  });
});

describe('CarteiraDetalhePagina', () => {
  beforeEach(() => configurar());

  it('mostra resumo, posições (BRL e USD) e histórico', async () => {
    const [, c, el] = await criar(CarteiraDetalhePagina, { id: '10' });
    expect(api.resumo).toHaveBeenCalledWith(10);
    expect(texto(el)).toContain('Corretora: XP');
    expect(texto(el)).toContain('PETR4');
    expect(texto(el)).toContain('AAPL');
    expect(c['alocacao']().valores).toEqual([3850, 1140]);
  });

  it('abre compra e venda e recarrega ao registrar', async () => {
    const [, c] = await criar(CarteiraDetalhePagina, { id: '10' });
    dialogo.open.mockReturnValue({ afterClosed: () => of(OPERACAO) });
    c['abrir']('COMPRA');
    expect(dialogo.open.mock.calls[0][1].data.tipo).toBe('COMPRA');
    expect(avisos.sucesso).toHaveBeenCalledWith('Compra de 100 PETR4 registrada.');
    expect(api.resumo).toHaveBeenCalledTimes(2);
    dialogo.open.mockReturnValue({ afterClosed: () => of(undefined) });
    c['abrir']('VENDA');
    expect(api.resumo).toHaveBeenCalledTimes(2);
  });

  it('erro ao carregar vira aviso', async () => {
    api.resumo.mockReturnValue(falha());
    const [, c] = await criar(CarteiraDetalhePagina, { id: '10' });
    expect(avisos.erro).toHaveBeenCalled();
    c['abrir']('COMPRA');
    expect(dialogo.open).not.toHaveBeenCalled();
  });
});

describe('OperacaoDialogo', () => {
  const fechar = vi.fn();
  function dialogoCom(tipo: 'COMPRA' | 'VENDA') {
    configurar([
      {
        provide: MAT_DIALOG_DATA,
        useValue: {
          tipo,
          carteiraId: 10,
          carteiraNome: 'Longo Prazo',
          posicoes: [POSICAO, { ...POSICAO_EUA, quantidade: 0 }],
        },
      },
      { provide: MatDialogRef, useValue: { close: fechar } },
    ]);
  }

  it('compra: carrega o catálogo, estima o valor e envia o pedido', async () => {
    dialogoCom('COMPRA');
    const [, c, el] = await criar(OperacaoDialogo);
    expect(api.acoes).toHaveBeenCalled();
    expect(c['opcoes']()).toHaveLength(2);
    c['form'].patchValue({ acaoId: 2, quantidade: 3 });
    expect(c['estimado']()).toBe(600);
    c['form'].patchValue({ precoUnitario: 10, corretagem: 2, data: '2026-11-20' });
    expect(c['estimado']()).toBe(30);
    const pedido = c['montarPedido']();
    expect(pedido).toMatchObject({
      carteiraId: 10,
      acaoId: 2,
      quantidade: 3,
      precoUnitario: 10,
      corretagem: 2,
    });
    expect(pedido.executadaEm).toContain('2026-11-20');
    c['confirmar']();
    expect(api.comprar).toHaveBeenCalled();
    expect(fechar).toHaveBeenCalledWith(OPERACAO);
    expect(texto(el)).toContain('Registrar compra');
  });

  it('venda: só oferece ações com saldo e mostra erro de quantidade insuficiente', async () => {
    dialogoCom('VENDA');
    const [f, c] = await criar(OperacaoDialogo);
    expect(api.acoes).not.toHaveBeenCalled();
    expect(c['opcoes']().map((o: Qualquer) => o['ticker'])).toEqual(['PETR4']);
    c['form'].patchValue({ acaoId: 1, quantidade: 500 });
    expect(c['montarPedido']().executadaEm).toBeNull();
    api.vender.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 422, error: { detail: 'Quantidade insuficiente' } }),
      ),
    );
    c['confirmar']();
    await f.whenStable();
    expect(texto(f.nativeElement)).toContain('Quantidade insuficiente');
    c['form'].patchValue({ acaoId: 0 });
    api.vender.mockClear();
    c['confirmar']();
    expect(api.vender).not.toHaveBeenCalled();
  });

  it('falha ao carregar o catálogo aparece no diálogo', async () => {
    dialogoCom('COMPRA');
    api.acoes.mockReturnValue(falha());
    const [, c] = await criar(OperacaoDialogo);
    expect(c['erro']()).toBe('falhou');
  });
});

describe('OperacoesPagina', () => {
  beforeEach(() => configurar());

  it('lista, filtra por tipo e pagina no servidor', async () => {
    const [, c, el] = await criar(OperacoesPagina);
    expect(texto(el)).toContain('Longo Prazo');
    expect(c['total']()).toBe(2);
    c['filtrar']('VENDA');
    expect(api.operacoes).toHaveBeenLastCalledWith({ page: 0, size: 20, tipo: 'VENDA' });
    c['mudarPagina']({ pageIndex: 2, pageSize: 50, length: 0 });
    expect(api.operacoes).toHaveBeenLastCalledWith({ page: 2, size: 50, tipo: 'VENDA' });
  });

  it('vazio e erro', async () => {
    api.operacoes.mockReturnValue(of(pagina([])));
    const [, c, el] = await criar(OperacoesPagina);
    expect(texto(el)).toContain('Nenhuma operação encontrada');
    api.operacoes.mockReturnValue(falha());
    c['carregar']();
    expect(avisos.erro).toHaveBeenCalled();
  });
});

describe('AcoesPagina (catálogo do investidor)', () => {
  beforeEach(() => configurar());

  it('lista, filtra por mercado, busca com atraso e pagina', async () => {
    const [, c, el] = await criar(AcoesPagina);
    vi.useFakeTimers();
    expect(texto(el)).toContain('Apple Inc.');
    expect(el.querySelector('.etiqueta.simulado')).not.toBeNull();
    c['filtrarMercado']('EUA');
    expect(api.acoes).toHaveBeenLastCalledWith({ busca: '', mercado: 'EUA', page: 0, size: 20 });
    c['busca'].setValue('apple');
    vi.advanceTimersByTime(350);
    expect(api.acoes).toHaveBeenLastCalledWith({
      busca: 'apple',
      mercado: 'EUA',
      page: 0,
      size: 20,
    });
    c['mudarPagina']({ pageIndex: 1, pageSize: 20, length: 40 });
    expect(api.acoes).toHaveBeenLastCalledWith({
      busca: 'apple',
      mercado: 'EUA',
      page: 1,
      size: 20,
    });
  });

  it('vazio e erro', async () => {
    api.acoes.mockReturnValue(of(pagina([])));
    const [, c, el] = await criar(AcoesPagina);
    expect(texto(el)).toContain('Nenhuma ação encontrada');
    api.acoes.mockReturnValue(falha());
    c['carregar']();
    expect(avisos.erro).toHaveBeenCalled();
  });
});

describe('AcaoDetalhePagina', () => {
  beforeEach(() => configurar());

  it('calcula variação, máxima e mínima do histórico', async () => {
    api.acao.mockReturnValue(of(ACAO_EUA));
    const [, c, el] = await criar(AcaoDetalhePagina, { id: '2' });
    expect(c['variacao']()).toBe(25); // 32 → 40
    expect(c['extremos']()).toEqual({ max: 40, min: 30 });
    expect(c['serie']()[0].y).toBe(32);
    expect(texto(el)).toContain('AAPL · Apple Inc.');
    expect(texto(el)).toContain('Em reais');
  });

  it('histórico curto não tem variação; erro vira aviso', async () => {
    api.historicoAcao.mockReturnValue(of(pagina([])));
    const [, c] = await criar(AcaoDetalhePagina, { id: '1' });
    expect(c['variacao']()).toBeNull();
    expect(c['extremos']()).toEqual({ max: null, min: null });
    api.acao.mockReturnValue(falha());
    c['acao'].set(null);
    await criar(AcaoDetalhePagina, { id: '3' });
    expect(avisos.erro).toHaveBeenCalled();
  });
});

describe('ContaPagina', () => {
  let sessao: Qualquer;
  beforeEach(() => {
    sessao = {
      usuario: () => ({ nome: 'Ivo', email: 'ivo@v.l' }),
      ehAdmin: () => false,
      alterarSenha: vi.fn(() => of(undefined)),
    };
    configurar([{ provide: SessaoService, useValue: sessao }]);
  });

  it('mostra o perfil e troca a senha', async () => {
    const [, c, el] = await criar(ContaPagina);
    expect(texto(el)).toContain('Investidor');
    c['salvar']();
    expect(sessao['alterarSenha']).not.toHaveBeenCalled();
    c['form'].setValue({
      senhaAtual: 'Antiga@1',
      senha: 'Nova@Senha1',
      confirmacao: 'Nova@Senha1',
    });
    c['salvar']();
    expect(sessao['alterarSenha']).toHaveBeenCalledWith('Antiga@1', 'Nova@Senha1');
    expect(avisos.sucesso).toHaveBeenCalled();
  });

  it('senha atual errada vira aviso de erro', async () => {
    sessao['alterarSenha'].mockReturnValue(falha());
    const [, c] = await criar(ContaPagina);
    c['form'].setValue({ senhaAtual: 'x', senha: 'Nova@Senha1', confirmacao: 'Nova@Senha1' });
    c['salvar']();
    expect(avisos.erro).toHaveBeenCalled();
    expect(RESUMO.nome).toBe('Longo Prazo');
  });
});
