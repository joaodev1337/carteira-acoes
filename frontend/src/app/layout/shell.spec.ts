import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { sessaoSalva, texto } from '../../testing/apoio';
import { SessaoService } from '../core/sessao.service';
import { MENUS, Shell } from './shell';

describe('Shell (moldura das áreas)', () => {
  function criar(area?: 'admin' | 'investidor') {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { data: of(area ? { area } : {}) } },
      ],
    });
    return TestBed.createComponent(Shell);
  }

  beforeEach(() => sessionStorage.clear());

  it('área do investidor: menu do investidor, sem faixa de admin, com crédito do autor', async () => {
    sessaoSalva('USER');
    const f = criar();
    await f.whenStable();
    const el = f.nativeElement as HTMLElement;
    expect(el.querySelectorAll('nav a')).toHaveLength(MENUS.investidor.length);
    expect(texto(el)).toContain('Área do investidor');
    expect(el.querySelector('.faixa-admin')).toBeNull();
    expect(texto(el)).toContain('criado por João Augusto');
    expect(el.querySelector('.avatar')?.textContent?.trim()).toBe('II');
  });

  it('área admin: menu e faixa de administrador', async () => {
    sessaoSalva('ADMIN');
    const f = criar('admin');
    await f.whenStable();
    const el = f.nativeElement as HTMLElement;
    expect(el.querySelector('.moldura.admin')).not.toBeNull();
    expect(texto(el)).toContain('Modo administrador');
    expect([...el.querySelectorAll('nav a')].map((a) => a.getAttribute('href'))).toContain(
      '/admin/usuarios',
    );
  });

  it('botão sair encerra a sessão', async () => {
    sessaoSalva('USER');
    const f = criar('investidor');
    const sair = vi
      .spyOn(TestBed.inject(SessaoService), 'sair')
      .mockImplementation(() => undefined);
    await f.whenStable();
    (f.nativeElement as HTMLElement)
      .querySelector<HTMLButtonElement>('button[aria-label="Sair"]')!
      .click();
    expect(sair).toHaveBeenCalled();
  });
});
