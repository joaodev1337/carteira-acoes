import { HttpErrorResponse } from '@angular/common/http';
import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MatDialog } from '@angular/material/dialog';
import { provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import {
  ACAO,
  ADMIN,
  ApiFalsa,
  CORRETORA,
  CVM,
  USUARIO,
  apiFalsa,
  dialogoFalso,
  pagina,
  proverApi,
  sessaoSalva,
  texto,
} from '../../../testing/apoio';
import { AvisosService } from '../../core/avisos.service';
import { AcoesAdminPagina } from './acoes-admin';
import { CorretorasAdminPagina } from './corretoras';
import { PainelAdminPagina } from './painel';
import { UsuariosAdminPagina } from './usuarios';

type Qualquer = Record<string, any>; // eslint-disable-line @typescript-eslint/no-explicit-any
const falha = () =>
  throwError(() => new HttpErrorResponse({ status: 409, error: { detail: 'conflito' } }));

afterEach(() => vi.useRealTimers());

let api: ApiFalsa;
let avisos: { sucesso: ReturnType<typeof vi.fn>; erro: ReturnType<typeof vi.fn> };
let dialogo: ReturnType<typeof dialogoFalso>;

beforeEach(() => {
  sessionStorage.clear();
  sessaoSalva('ADMIN');
  api = apiFalsa();
  avisos = { sucesso: vi.fn(), erro: vi.fn() };
  dialogo = dialogoFalso(true);
  TestBed.configureTestingModule({
    providers: [
      provideRouter([]),
      proverApi(api),
      { provide: AvisosService, useValue: avisos },
      { provide: MatDialog, useValue: dialogo },
    ],
  });
});

async function criar<T>(tipo: Type<T>): Promise<[ComponentFixture<T>, Qualquer, HTMLElement]> {
  const f = TestBed.createComponent(tipo);
  await f.whenStable();
  return [f, f.componentInstance as unknown as Qualquer, f.nativeElement as HTMLElement];
}

describe('PainelAdminPagina', () => {
  it('mostra os números da plataforma e atualiza todas as cotações', async () => {
    const [f, c, el] = await criar(PainelAdminPagina);
    expect(texto(el)).toContain('Painel administrativo');
    expect(texto(el)).toContain('2 investidores ativos');
    c['atualizarCotacoes']();
    await f.whenStable();
    expect(texto(el)).toContain('2 de 2 atualizadas');
    expect(avisos.sucesso).toHaveBeenCalledWith('2/2 cotações atualizadas.');
  });

  it('erros viram aviso', async () => {
    api.painelAdmin.mockReturnValue(falha());
    api.atualizarTodasCotacoes.mockReturnValue(falha());
    const [, c] = await criar(PainelAdminPagina);
    c['atualizarCotacoes']();
    expect(avisos.erro).toHaveBeenCalledTimes(2);
    expect(c['atualizando']()).toBe(false);
  });
});

describe('UsuariosAdminPagina', () => {
  it('lista usuários marcando o próprio admin e busca com atraso', async () => {
    const [, c, el] = await criar(UsuariosAdminPagina);
    vi.useFakeTimers();
    expect(texto(el)).toContain('(você)');
    expect(el.querySelector('.etiqueta.admin')).not.toBeNull();
    c['busca'].setValue('ivo');
    vi.advanceTimersByTime(350);
    expect(api.usuarios).toHaveBeenLastCalledWith({ busca: 'ivo', page: 0, size: 20 });
    c['mudarPagina']({ pageIndex: 1, pageSize: 20, length: 30 });
    expect(api.usuarios).toHaveBeenLastCalledWith({ busca: 'ivo', page: 1, size: 20 });
  });

  it('cria, edita e redefine senha', async () => {
    const [f, c, el] = await criar(UsuariosAdminPagina);
    c['novo']();
    await f.whenStable();
    expect(texto(el)).toContain('Novo usuário');
    expect(c['podeSalvar']()).toBe(false);
    c['form'].patchValue({ nome: 'Bia', email: 'bia@v.l', senha: 'Senha@Forte1', papel: 'ADMIN' });
    expect(c['podeSalvar']()).toBe(true);
    c['salvar']();
    expect(api.criarUsuario).toHaveBeenCalledWith({
      nome: 'Bia',
      email: 'bia@v.l',
      senha: 'Senha@Forte1',
      papel: 'ADMIN',
    });
    expect(c['modo']()).toBe('fechado');

    c['editar'](USUARIO);
    c['form'].patchValue({ ativo: false });
    c['salvar']();
    expect(api.atualizarUsuario).toHaveBeenCalledWith(2, {
      nome: USUARIO.nome,
      email: USUARIO.email,
      ativo: false,
    });

    c['redefinirSenha'](USUARIO);
    expect(c['podeSalvar']()).toBe(false);
    c['form'].patchValue({ senha: 'Outra@Senha2' });
    c['salvar']();
    expect(api.definirSenha).toHaveBeenCalledWith(2, 'Outra@Senha2');
    expect(avisos.sucesso).toHaveBeenCalledTimes(3);

    c['fechar']();
    expect(c['podeSalvar']()).toBe(false);
    c['salvar']();
    expect(api.criarUsuario).toHaveBeenCalledTimes(1);
  });

  it('troca o perfil com confirmação e mostra as carteiras do investidor (só leitura)', async () => {
    const [f, c, el] = await criar(UsuariosAdminPagina);
    c['trocarPapel'](USUARIO);
    expect(dialogo.open.mock.calls[0][1].data.perigo).toBe(true);
    expect(api.alterarPapel).toHaveBeenCalledWith(2, 'ADMIN');
    c['trocarPapel'](ADMIN);
    expect(api.alterarPapel).toHaveBeenLastCalledWith(1, 'USER');
    c['verCarteiras'](USUARIO);
    await f.whenStable();
    expect(texto(el)).toContain('Carteiras de Ivo Investidor');
    expect(texto(el)).toContain('somente leitura');
    api.carteirasDoUsuario.mockReturnValue(of(pagina([])));
    c['verCarteiras'](USUARIO);
    await f.whenStable();
    expect(texto(el)).toContain('não tem carteiras');
  });

  it('erros da API viram aviso', async () => {
    api.usuarios.mockReturnValue(falha());
    api.criarUsuario.mockReturnValue(falha());
    api.alterarPapel.mockReturnValue(falha());
    api.carteirasDoUsuario.mockReturnValue(falha());
    const [, c, el] = await criar(UsuariosAdminPagina);
    expect(texto(el)).toContain('Nenhum usuário encontrado');
    c['novo']();
    c['form'].patchValue({ nome: 'Bia', email: 'bia@v.l', senha: 'Senha@Forte1' });
    c['salvar']();
    c['trocarPapel'](USUARIO);
    c['verCarteiras'](USUARIO);
    expect(avisos.erro).toHaveBeenCalledTimes(4);
  });
});

describe('CorretorasAdminPagina', () => {
  it('busca na CVM e cadastra a corretora encontrada', async () => {
    const [f, c, el] = await criar(CorretorasAdminPagina);
    expect(texto(el)).toContain('Corretoras cadastradas (1)');
    c['buscarCvm']();
    expect(api.buscarNaCvm).not.toHaveBeenCalled(); // termo curto
    c['termo'].setValue('btg');
    c['buscarCvm']();
    expect(api.buscarNaCvm).toHaveBeenCalledWith('btg');
    expect(c['resultadosCvm']()).toHaveLength(2);
    c['cadastrar'](CVM.cnpj);
    expect(api.cadastrarCorretora).toHaveBeenCalledWith(CVM.cnpj);
    expect(c['resultadosCvm']()[0].cadastrada).toBe(true);
    await f.whenStable();
  });

  it('consulta CNPJ (Receita + CVM) e mostra a prévia', async () => {
    const [f, c, el] = await criar(CorretorasAdminPagina);
    c['consultar']();
    expect(api.consultarCnpj).not.toHaveBeenCalled();
    c['cnpj'].setValue('02.332.886/0001-04');
    c['consultar']();
    expect(api.consultarCnpj).toHaveBeenCalledWith('02.332.886/0001-04');
    expect(c['previa']().razaoSocial).toBe(CORRETORA.razaoSocial);
    await f.whenStable();
    expect(el).toBeTruthy();
  });

  it('busca sem resultados, exclusão e erros', async () => {
    api.buscarNaCvm.mockReturnValue(of([]));
    const [, c] = await criar(CorretorasAdminPagina);
    c['termo'].setValue('zzz');
    c['buscarCvm']();
    expect(c['buscou']()).toBe(true);
    c['excluir'](CORRETORA);
    expect(api.excluirCorretora).toHaveBeenCalledWith(7);

    api.buscarNaCvm.mockReturnValue(falha());
    api.consultarCnpj.mockReturnValue(falha());
    api.cadastrarCorretora.mockReturnValue(falha());
    api.excluirCorretora.mockReturnValue(falha());
    api.corretoras.mockReturnValue(falha());
    c['buscarCvm']();
    c['cnpj'].setValue('02332886000104');
    c['consultar']();
    c['cadastrar']('02332886000104');
    c['excluir'](CORRETORA);
    c['carregar']();
    expect(avisos.erro).toHaveBeenCalledTimes(5);
    expect(c['buscando']()).toBe(false);
  });
});

describe('AcoesAdminPagina', () => {
  it('consulta o ticker no provedor e cadastra', async () => {
    const [f, c, el] = await criar(AcoesAdminPagina);
    expect(texto(el)).toContain('Ações cadastradas (2)');
    c['form'].setValue({ ticker: ' itsa4 ', mercado: 'BRASIL' });
    c['consultar']();
    expect(api.consultarTicker).toHaveBeenCalledWith('ITSA4', 'BRASIL');
    await f.whenStable();
    expect(texto(el)).toContain('Itaúsa');
    c['cadastrar']();
    expect(api.cadastrarAcao).toHaveBeenCalledWith(' itsa4 ', 'BRASIL');
    expect(c['previa']()).toBeNull();
    expect(avisos.sucesso).toHaveBeenCalledWith('ITSA4 adicionada ao catálogo.');
  });

  it('atualiza uma, todas, pagina e exclui', async () => {
    const [, c] = await criar(AcoesAdminPagina);
    c['atualizar'](ACAO);
    expect(c['acoes']()[0].cotacaoAtual).toBe(39);
    c['atualizarTodas']();
    expect(avisos.sucesso).toHaveBeenLastCalledWith('2/2 cotações atualizadas, 0 falha(s).');
    c['mudarPagina']({ pageIndex: 1, pageSize: 20, length: 40 });
    expect(api.acoes).toHaveBeenLastCalledWith({ page: 1, size: 20 });
    c['excluir'](ACAO);
    expect(api.excluirAcao).toHaveBeenCalledWith(1);
  });

  it('erros (ticker duplicado, exclusão negada) viram aviso', async () => {
    api.acoes.mockReturnValue(of(pagina([])));
    api.cadastrarAcao.mockReturnValue(falha());
    api.excluirAcao.mockReturnValue(falha());
    const [, c, el] = await criar(AcoesAdminPagina);
    expect(texto(el)).toContain('Catálogo vazio');
    c['form'].setValue({ ticker: 'PETR4', mercado: 'BRASIL' });
    c['cadastrar']();
    c['excluir'](ACAO);
    api.acoes.mockReturnValue(falha());
    c['carregar']();
    expect(avisos.erro).toHaveBeenCalledTimes(3);
    expect(c['ocupado']()).toBe(false);
  });
});
