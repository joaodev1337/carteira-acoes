import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { texto } from '../../../testing/apoio';
import { AvisosService } from '../../core/avisos.service';
import { SessaoService } from '../../core/sessao.service';
import { CadastroPagina, REGRAS_SENHA, senhaForte, senhasIguais } from './cadastro';
import { LoginPagina, destinoSeguro } from './login';
import { FormControl, FormGroup } from '@angular/forms';

type Qualquer = Record<string, any>; // eslint-disable-line @typescript-eslint/no-explicit-any

function sessaoFalsa() {
  return {
    login: vi.fn(() => of({ papel: 'USER' })),
    cadastrar: vi.fn(() => of({})),
    inicioDe: (p: string) => (p === 'ADMIN' ? '/admin' : '/inicio'),
  };
}

describe('LoginPagina', () => {
  let sessao: ReturnType<typeof sessaoFalsa>;
  let navegar: ReturnType<typeof vi.fn>;

  beforeEach(() => {
    sessao = sessaoFalsa();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: SessaoService, useValue: sessao }],
    });
    navegar = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true) as never;
  });

  async function criar(inputs: Qualquer = {}) {
    const f = TestBed.createComponent(LoginPagina);
    Object.entries(inputs).forEach(([k, v]) => f.componentRef.setInput(k, v));
    await f.whenStable();
    return f;
  }

  it('destinoSeguro só aceita caminhos internos', () => {
    expect(destinoSeguro('/carteiras/1')).toBe('/carteiras/1');
    expect(destinoSeguro('//evil.com')).toBeNull();
    expect(destinoSeguro('https://evil.com')).toBeNull();
    expect(destinoSeguro('/login?x=1')).toBeNull();
    expect(destinoSeguro(undefined)).toBeNull();
  });

  it('mostra aviso de sessão expirada, credenciais de demonstração e crédito do autor', async () => {
    const f = await criar({ motivo: 'expirada' });
    const el = f.nativeElement as HTMLElement;
    expect(texto(el)).toContain('Sua sessão expirou');
    expect(texto(el)).toContain('investidor@vertice.local');
    expect(texto(el)).toContain('João Augusto');
  });

  it('entra e vai para a área do papel (ou para o returnUrl interno)', async () => {
    const f = await criar();
    const c = f.componentInstance as unknown as Qualquer;
    c['form'].setValue({ email: 'ivo@vertice.local', senha: 'Senha@1' });
    c['entrar']();
    expect(sessao.login).toHaveBeenCalledWith('ivo@vertice.local', 'Senha@1');
    expect(navegar).toHaveBeenCalledWith('/inicio');

    f.componentRef.setInput('returnUrl', '/carteiras/10');
    c['entrar']();
    expect(navegar).toHaveBeenLastCalledWith('/carteiras/10');
  });

  it('não envia formulário inválido e mostra erro do servidor', async () => {
    const f = await criar();
    const c = f.componentInstance as unknown as Qualquer;
    c['entrar']();
    expect(sessao.login).not.toHaveBeenCalled();

    sessao.login.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({ status: 401, error: { detail: 'E-mail ou senha inválidos' } }),
      ) as never,
    );
    c['form'].setValue({ email: 'x@y.z', senha: 'errada' });
    c['entrar']();
    await f.whenStable();
    expect(texto(f.nativeElement)).toContain('E-mail ou senha inválidos');
    c['mostrarSenha'].set(true);
    await f.whenStable();
    expect(
      (f.nativeElement as HTMLElement)
        .querySelector('input[formcontrolname="senha"]')
        ?.getAttribute('type'),
    ).toBe('text');
  });
});

describe('CadastroPagina', () => {
  let sessao: ReturnType<typeof sessaoFalsa>;
  let avisos: { sucesso: ReturnType<typeof vi.fn> };

  beforeEach(() => {
    sessao = sessaoFalsa();
    avisos = { sucesso: vi.fn() };
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: SessaoService, useValue: sessao },
        { provide: AvisosService, useValue: avisos },
      ],
    });
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  it('validadores seguem a política de senha do backend', () => {
    expect(REGRAS_SENHA).toHaveLength(5);
    expect(senhaForte(new FormControl('Senha@Forte1'))).toBeNull();
    expect(senhaForte(new FormControl('fraca'))).toEqual({ senhaFraca: true });
    expect(senhaForte(new FormControl(null))).toEqual({ senhaFraca: true });
    const g = new FormGroup({ senha: new FormControl('a'), confirmacao: new FormControl('b') });
    expect(senhasIguais(g)).toEqual({ diferentes: true });
    g.controls.confirmacao.setValue('a');
    expect(senhasIguais(g)).toBeNull();
  });

  it('marca as regras atendidas enquanto digita e cadastra + entra', async () => {
    const f = TestBed.createComponent(CadastroPagina);
    await f.whenStable();
    const c = f.componentInstance as unknown as Qualquer;
    c['form'].setValue({
      nome: ' Ivo ',
      email: 'ivo@v.l',
      senha: 'Senha@Forte1',
      confirmacao: 'Senha@Forte1',
    });
    await f.whenStable();
    expect((f.nativeElement as HTMLElement).querySelectorAll('.regras li.ok')).toHaveLength(5);
    c['cadastrar']();
    expect(sessao.cadastrar).toHaveBeenCalledWith('Ivo', 'ivo@v.l', 'Senha@Forte1');
    expect(sessao.login).toHaveBeenCalled();
    expect(avisos.sucesso).toHaveBeenCalled();
  });

  it('não envia com senhas diferentes e exibe erro da API', async () => {
    const f = TestBed.createComponent(CadastroPagina);
    await f.whenStable();
    const c = f.componentInstance as unknown as Qualquer;
    c['form'].setValue({
      nome: 'Ivo',
      email: 'ivo@v.l',
      senha: 'Senha@Forte1',
      confirmacao: 'Outra@Senha1',
    });
    c['cadastrar']();
    expect(sessao.cadastrar).not.toHaveBeenCalled();

    sessao.cadastrar.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 409, error: { detail: 'E-mail já cadastrado' } }),
      ) as never,
    );
    c['form'].controls.confirmacao.setValue('Senha@Forte1');
    c['cadastrar']();
    await f.whenStable();
    expect(texto(f.nativeElement)).toContain('E-mail já cadastrado');
  });
});
