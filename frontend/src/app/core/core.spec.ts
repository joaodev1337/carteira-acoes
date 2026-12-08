import {
  HttpErrorResponse,
  HttpClient,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { sessaoSalva } from '../../testing/apoio';
import { ApiService, parametros } from './api.service';
import { authInterceptor } from './auth.interceptor';
import { AvisosService, codigoDeErro, mensagemDeErro } from './avisos.service';
import { SessaoService } from './sessao.service';

function configurar() {
  TestBed.configureTestingModule({
    providers: [
      provideRouter([]),
      provideHttpClient(withInterceptors([authInterceptor])),
      provideHttpClientTesting(),
    ],
  });
  return TestBed.inject(HttpTestingController);
}

describe('SessaoService', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    sessionStorage.clear();
    http = configurar();
  });
  afterEach(() => http.verify());

  it('faz login, guarda o token no sessionStorage e calcula a expiração', () => {
    const sessao = TestBed.inject(SessaoService);
    let papel = '';
    sessao.login(' Ivo@Vertice.local ', 'Senha@1').subscribe((s) => (papel = s.papel));
    const req = http.expectOne('/api/auth/login');
    expect(req.request.body).toEqual({ email: ' Ivo@Vertice.local ', senha: 'Senha@1' });
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({ token: 'jwt', tipo: 'Bearer', expiraEm: 3600, papel: 'USER', nome: 'Ivo Silva' });

    expect(papel).toBe('USER');
    expect(sessao.token()).toBe('jwt');
    expect(sessao.autenticado()).toBe(true);
    expect(sessao.ehAdmin()).toBe(false);
    expect(sessao.primeiroNome()).toBe('Ivo');
    expect(sessao.usuario()?.email).toBe('ivo@vertice.local');
    const salvo = JSON.parse(sessionStorage.getItem('vertice.sessao')!);
    expect(salvo.expiraEmMs).toBeGreaterThan(Date.now() + 3_500_000);
  });

  it('confirma o papel no servidor e corrige o que estiver adulterado no navegador', () => {
    sessaoSalva('ADMIN');
    const sessao = TestBed.inject(SessaoService);
    expect(sessao.ehAdmin()).toBe(true);
    sessao.confirmarNoServidor().subscribe();
    http.expectOne('/api/auth/me').flush({ id: 2, nome: 'Ivo', email: 'i@v.l', papel: 'USER' });
    expect(sessao.ehAdmin()).toBe(false);
  });

  it('sem token nem pergunta ao servidor', () => {
    let resultado: unknown = 'x';
    TestBed.inject(SessaoService)
      .confirmarNoServidor()
      .subscribe((r) => (resultado = r));
    expect(resultado).toBeNull();
  });

  it('ignora sessão guardada corrompida ou expirada', () => {
    sessionStorage.setItem('vertice.sessao', '{nao-e-json');
    expect(TestBed.inject(SessaoService).autenticado()).toBe(false);
  });

  it('sessão que expira durante o uso some ao pedir o token', () => {
    sessaoSalva('USER');
    const sessao = TestBed.inject(SessaoService);
    vi.spyOn(Date, 'now').mockReturnValue(Date.now() + 7_200_000);
    expect(sessao.token()).toBeNull();
    expect(sessao.autenticado()).toBe(false);
    vi.restoreAllMocks();
  });

  it('cadastro, troca de senha e saída', () => {
    sessaoSalva('USER');
    const sessao = TestBed.inject(SessaoService);
    const router = TestBed.inject(Router);
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    sessao.cadastrar('Ana', 'a@b.c', 'X').subscribe();
    http.expectOne('/api/auth/cadastro').flush({});
    sessao.alterarSenha('a', 'b').subscribe();
    const put = http.expectOne('/api/auth/senha');
    expect(put.request.headers.get('Authorization')).toBe('Bearer tok-USER');
    put.flush(null);
    expect(sessao.inicioDe('ADMIN')).toBe('/admin');
    expect(sessao.inicioDe(null)).toBe('/inicio');
    sessao.sair('expirada');
    expect(sessao.autenticado()).toBe(false);
    expect(nav).toHaveBeenCalledWith(['/login'], { queryParams: { motivo: 'expirada' } });
    sessao.sair();
    expect(nav).toHaveBeenLastCalledWith(['/login'], {});
  });
});

describe('authInterceptor', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    sessionStorage.clear();
    http = configurar();
  });
  afterEach(() => http.verify());

  it('anexa o Bearer só às chamadas da própria API', () => {
    sessaoSalva('USER');
    const cliente = TestBed.inject(HttpClient);
    cliente.get('/api/carteiras').subscribe();
    cliente.get('https://outro-site.com/dados').subscribe();
    expect(http.expectOne('/api/carteiras').request.headers.get('Authorization')).toBe(
      'Bearer tok-USER',
    );
    expect(
      http.expectOne('https://outro-site.com/dados').request.headers.has('Authorization'),
    ).toBe(false);
  });

  it('401 com token encerra a sessão e leva ao login', () => {
    sessaoSalva('USER');
    const sessao = TestBed.inject(SessaoService);
    const sair = vi.spyOn(sessao, 'sair').mockImplementation(() => undefined);
    let erro: unknown;
    TestBed.inject(HttpClient)
      .get('/api/carteiras')
      .subscribe({ error: (e) => (erro = e) });
    http.expectOne('/api/carteiras').flush(null, { status: 401, statusText: 'x' });
    expect(sair).toHaveBeenCalledWith('expirada');
    expect((erro as HttpErrorResponse).status).toBe(401);
  });

  it('403 não derruba a sessão', () => {
    sessaoSalva('USER');
    const sair = vi.spyOn(TestBed.inject(SessaoService), 'sair');
    TestBed.inject(HttpClient)
      .get('/api/usuarios')
      .subscribe({ error: () => undefined });
    http.expectOne('/api/usuarios').flush(null, { status: 403, statusText: 'x' });
    expect(sair).not.toHaveBeenCalled();
  });
});

describe('ApiService', () => {
  let http: HttpTestingController;
  let api: ApiService;
  beforeEach(() => {
    sessionStorage.clear();
    http = configurar();
    api = TestBed.inject(ApiService);
  });
  afterEach(() => http.verify());

  it('parametros() descarta vazios e apara espaços', () => {
    const p = parametros({ busca: '  petr ', mercado: '', page: 0, x: null, y: undefined });
    expect(p.keys()).toEqual(['busca', 'page']);
    expect(p.get('busca')).toBe('petr');
    expect(parametros().keys()).toEqual([]);
  });

  it('chama cada endpoint com o método e a URL certos', () => {
    const chamadas: [() => unknown, string, string][] = [
      [
        () => api.acoes({ busca: 'pe', mercado: 'BRASIL' }),
        'GET',
        '/api/acoes?busca=pe&mercado=BRASIL',
      ],
      [() => api.acao(1), 'GET', '/api/acoes/1'],
      [() => api.consultarTicker(' aapl ', 'EUA'), 'GET', '/api/acoes/ticker/aapl?mercado=EUA'],
      [() => api.historicoAcao(1), 'GET', '/api/acoes/1/historico?size=100'],
      [() => api.cadastrarAcao(' itsa4 ', 'BRASIL'), 'POST', '/api/acoes'],
      [() => api.atualizarCotacao(1), 'POST', '/api/acoes/1/cotacao'],
      [() => api.atualizarTodasCotacoes(), 'POST', '/api/acoes/atualizar-cotacoes'],
      [() => api.excluirAcao(1), 'DELETE', '/api/acoes/1'],
      [() => api.corretoras({ busca: 'xp' }), 'GET', '/api/corretoras?busca=xp'],
      [() => api.consultarCnpj('02.332.886/0001-04'), 'GET', '/api/corretoras/cnpj/02332886000104'],
      [() => api.buscarNaCvm('btg'), 'GET', '/api/corretoras/cvm?busca=btg'],
      [() => api.cadastrarCorretora('02.332.886/0001-04'), 'POST', '/api/corretoras'],
      [() => api.excluirCorretora(3), 'DELETE', '/api/corretoras/3'],
      [() => api.carteiras(), 'GET', '/api/carteiras?size=100'],
      [() => api.carteira(4), 'GET', '/api/carteiras/4'],
      [() => api.criarCarteira('A', 7), 'POST', '/api/carteiras'],
      [() => api.renomearCarteira(4, 'B'), 'PUT', '/api/carteiras/4'],
      [() => api.excluirCarteira(4), 'DELETE', '/api/carteiras/4'],
      [() => api.posicoes(4), 'GET', '/api/carteiras/4/acoes?size=100'],
      [() => api.resumo(4), 'GET', '/api/carteiras/4/resumo'],
      [() => api.carteirasDoUsuario(2), 'GET', '/api/usuarios/2/carteiras?size=100'],
      [
        () => api.comprar({ carteiraId: 1, acaoId: 1, quantidade: 1 }),
        'POST',
        '/api/operacoes/compras',
      ],
      [
        () => api.vender({ carteiraId: 1, acaoId: 1, quantidade: 1 }),
        'POST',
        '/api/operacoes/vendas',
      ],
      [() => api.operacoes({ tipo: 'VENDA' }), 'GET', '/api/operacoes?tipo=VENDA'],
      [() => api.historicoCarteira(4), 'GET', '/api/operacoes/carteiras/4?size=50'],
      [() => api.painelAdmin(), 'GET', '/api/admin/painel'],
      [() => api.usuarios({ busca: 'ana' }), 'GET', '/api/usuarios?busca=ana'],
      [
        () => api.criarUsuario({ nome: 'A', email: 'a@b.c', senha: 'x', papel: 'USER' }),
        'POST',
        '/api/usuarios',
      ],
      [
        () => api.atualizarUsuario(2, { nome: 'A', email: 'a@b.c', ativo: false }),
        'PUT',
        '/api/usuarios/2',
      ],
      [() => api.definirSenha(2, 'x'), 'PUT', '/api/usuarios/2/senha'],
      [() => api.alterarPapel(2, 'ADMIN'), 'PUT', '/api/usuarios/2/papel'],
    ];
    for (const [chamar, metodo, url] of chamadas) {
      (chamar() as { subscribe: () => void }).subscribe();
      const req = http.expectOne((r) => r.urlWithParams === url);
      expect(req.request.method).toBe(metodo);
      req.flush({});
    }
  });

  it('normaliza ticker e CNPJ no corpo', () => {
    api.cadastrarAcao(' itsa4 ', 'BRASIL').subscribe();
    expect(http.expectOne('/api/acoes').request.body).toEqual({
      ticker: 'ITSA4',
      mercado: 'BRASIL',
    });
    api.cadastrarCorretora('02.332.886/0001-04').subscribe();
    expect(http.expectOne('/api/corretoras').request.body).toEqual({ cnpj: '02332886000104' });
  });
});

describe('Avisos e mensagens de erro', () => {
  const erroHttp = (status: number, error: unknown) => new HttpErrorResponse({ status, error });

  it('traduz ProblemDetail, campos de validação, rede e erros genéricos', () => {
    expect(mensagemDeErro(erroHttp(0, null))).toContain('servidor');
    expect(mensagemDeErro(erroHttp(400, { campos: { email: 'inválido' } }))).toBe(
      'email: inválido',
    );
    expect(mensagemDeErro(erroHttp(409, { detail: 'Ticker já cadastrado' }))).toBe(
      'Ticker já cadastrado',
    );
    expect(mensagemDeErro(erroHttp(403, null))).toContain('permissão');
    expect(mensagemDeErro(erroHttp(500, { title: 'Erro interno' }))).toBe('Erro interno');
    expect(mensagemDeErro(erroHttp(502, null))).toBe('Erro 502');
    expect(mensagemDeErro(new Error('falhou'))).toBe('falhou');
    expect(mensagemDeErro('???')).toBe('Erro inesperado.');
    expect(codigoDeErro(erroHttp(409, { codigo: 'TICKER_DUPLICADO' }))).toBe('TICKER_DUPLICADO');
    expect(codigoDeErro(erroHttp(409, null))).toBeNull();
    expect(codigoDeErro(new Error('x'))).toBeNull();
  });

  it('AvisosService abre o snackbar com o estilo de cada tipo', () => {
    const snack = { open: vi.fn() };
    TestBed.configureTestingModule({ providers: [{ provide: MatSnackBar, useValue: snack }] });
    const avisos = TestBed.inject(AvisosService);
    avisos.sucesso('ok');
    avisos.alerta('atenção');
    avisos.erro(new Error('ruim'));
    expect(snack.open.mock.calls.map((c) => c[2].panelClass)).toEqual([
      'aviso-sucesso',
      'aviso-alerta',
      'aviso-erro',
    ]);
    expect(snack.open.mock.calls[2][0]).toBe('ruim');
  });
});

describe('PaginadorPt', () => {
  it('textos e faixa em português', async () => {
    const { PaginadorPt } = await import('./paginador-pt');
    const p = new PaginadorPt();
    expect(p.itemsPerPageLabel).toBe('Itens por página');
    expect(p.getRangeLabel(0, 20, 0)).toBe('0 de 0');
    expect(p.getRangeLabel(1, 20, 45)).toBe('21 – 40 de 45');
    expect(p.getRangeLabel(2, 20, 45)).toBe('41 – 45 de 45');
  });
});
