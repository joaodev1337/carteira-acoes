import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { debounceTime, distinctUntilChanged, filter, forkJoin, map, of, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Papel, ResumoCarteira, Usuario } from '../../core/modelos';
import { SessaoService } from '../../core/sessao.service';
import { Cabecalho, ConfirmarDialogo, DadosConfirmacao, Vazio } from '../../shared/componentes';
import { DinheiroPipe, tom } from '../../shared/formatos';
import { senhaForte } from '../publico/cadastro';

/** Gestão de usuários (ADMIN): criar, editar, ativar/desativar, perfil, senha e carteiras. */
@Component({
  selector: 'app-usuarios-admin',
  imports: [
    ReactiveFormsModule,
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatIconModule,
    MatMenuModule,
    MatPaginatorModule,
    MatSlideToggleModule,
    Cabecalho,
    Vazio,
    DinheiroPipe,
  ],
  styles: `
    .painel-lateral {
      border-color: #f6d48b;
      background: #fffdf7;
      margin-bottom: 18px;
    }
    .carteiras-usuario {
      margin-top: 18px;
    }
  `,
  template: `
    <app-cabecalho
      titulo="Usuários"
      sobretitulo="Administração"
      subtitulo="Contas de investidores e administradores."
    >
      <button mat-flat-button (click)="novo()"><mat-icon>person_add</mat-icon> Novo usuário</button>
    </app-cabecalho>

    @if (modo() !== 'fechado') {
      <section class="cartao painel-lateral">
        <h2>
          {{
            modo() === 'novo'
              ? 'Novo usuário'
              : modo() === 'senha'
                ? 'Redefinir senha de ' + selecionado()?.nome
                : 'Editar ' + selecionado()?.nome
          }}
        </h2>
        <form class="formulario" [formGroup]="form" (ngSubmit)="salvar()">
          @if (modo() !== 'senha') {
            <mat-form-field>
              <mat-label>Nome</mat-label>
              <input matInput formControlName="nome" maxlength="100" />
            </mat-form-field>
            <mat-form-field>
              <mat-label>E-mail</mat-label>
              <input matInput type="email" formControlName="email" />
            </mat-form-field>
          }
          @if (modo() === 'novo') {
            <mat-form-field>
              <mat-label>Perfil</mat-label>
              <mat-select formControlName="papel">
                <mat-option value="USER">Investidor</mat-option>
                <mat-option value="ADMIN">Administrador</mat-option>
              </mat-select>
            </mat-form-field>
          }
          @if (modo() === 'novo' || modo() === 'senha') {
            <mat-form-field>
              <mat-label>{{ modo() === 'senha' ? 'Nova senha' : 'Senha inicial' }}</mat-label>
              <input matInput type="password" formControlName="senha" autocomplete="new-password" />
              <mat-hint>Maiúscula, minúscula, número e símbolo</mat-hint>
            </mat-form-field>
          }
          @if (modo() === 'editar') {
            <mat-slide-toggle formControlName="ativo">Conta ativa</mat-slide-toggle>
          }
          <div class="linha-botoes largo">
            <button mat-button type="button" (click)="fechar()">Cancelar</button>
            <button mat-flat-button type="submit" [disabled]="!podeSalvar()">Salvar</button>
          </div>
        </form>
      </section>
    }

    <section class="cartao">
      <div class="barra-filtros">
        <mat-form-field>
          <mat-label>Buscar por nome ou e-mail</mat-label>
          <input matInput [formControl]="busca" />
          <mat-icon matSuffix>search</mat-icon>
        </mat-form-field>
      </div>
      @if (usuarios().length === 0) {
        <app-vazio icone="group_off" titulo="Nenhum usuário encontrado" />
      } @else {
        <div class="tabela-rolagem">
          <table class="tabela">
            <thead>
              <tr>
                <th>Nome</th>
                <th>E-mail</th>
                <th>Perfil</th>
                <th>Situação</th>
                <th>Criado em</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (u of usuarios(); track u.id) {
                <tr>
                  <td>
                    {{ u.nome }}
                    @if (u.email === meuEmail()) {
                      <span class="suave miudo">(você)</span>
                    }
                  </td>
                  <td class="suave">{{ u.email }}</td>
                  <td>
                    <span class="etiqueta" [class.admin]="u.papel === 'ADMIN'">{{
                      u.papel === 'ADMIN' ? 'Administrador' : 'Investidor'
                    }}</span>
                  </td>
                  <td>
                    <span class="etiqueta" [class.inativo]="!u.ativo" [class.compra]="u.ativo">{{
                      u.ativo ? 'Ativo' : 'Inativo'
                    }}</span>
                  </td>
                  <td class="suave">{{ u.criadoEm | date: 'dd/MM/yyyy' }}</td>
                  <td class="acoes-linha">
                    <button
                      mat-icon-button
                      [matMenuTriggerFor]="menu"
                      [attr.aria-label]="'Ações para ' + u.nome"
                    >
                      <mat-icon>more_vert</mat-icon>
                    </button>
                    <mat-menu #menu="matMenu">
                      <button mat-menu-item (click)="editar(u)">
                        <mat-icon>edit</mat-icon> Editar
                      </button>
                      <button mat-menu-item (click)="redefinirSenha(u)">
                        <mat-icon>key</mat-icon> Redefinir senha
                      </button>
                      <button
                        mat-menu-item
                        (click)="trocarPapel(u)"
                        [disabled]="u.email === meuEmail()"
                      >
                        <mat-icon>swap_horiz</mat-icon> Tornar
                        {{ u.papel === 'ADMIN' ? 'investidor' : 'administrador' }}
                      </button>
                      @if (u.papel === 'USER') {
                        <button mat-menu-item (click)="verCarteiras(u)">
                          <mat-icon>account_balance_wallet</mat-icon> Ver carteiras
                        </button>
                      }
                    </mat-menu>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
      <mat-paginator
        [length]="total()"
        [pageIndex]="pagina()"
        [pageSize]="20"
        (page)="mudarPagina($event)"
        aria-label="Paginação de usuários"
      />
    </section>

    @if (carteirasDe(); as c) {
      <section class="cartao carteiras-usuario">
        <header>
          <h2>
            Carteiras de {{ c.usuario.nome }} <span class="suave miudo">(somente leitura)</span>
          </h2>
          <button mat-icon-button (click)="carteirasDe.set(null)" aria-label="Fechar">
            <mat-icon>close</mat-icon>
          </button>
        </header>
        @if (c.resumos.length === 0) {
          <app-vazio icone="account_balance_wallet" titulo="Este investidor não tem carteiras" />
        } @else {
          <table class="tabela">
            <thead>
              <tr>
                <th>Carteira</th>
                <th>Corretora</th>
                <th class="num">Ativos</th>
                <th class="num">Patrimônio</th>
                <th class="num">Resultado</th>
              </tr>
            </thead>
            <tbody>
              @for (r of c.resumos; track r.carteiraId) {
                <tr>
                  <td>{{ r.nome }}</td>
                  <td class="suave">{{ r.corretoraNome }}</td>
                  <td class="num">{{ r.quantidadeAtivos }}</td>
                  <td class="num">{{ r.patrimonioTotalBrl | dinheiro }}</td>
                  <td class="num" [class]="'num ' + tom(r.lucroTotalBrl)">
                    {{ r.lucroTotalBrl | dinheiro }}
                  </td>
                </tr>
              }
            </tbody>
          </table>
        }
      </section>
    }
  `,
})
export class UsuariosAdminPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  private readonly dialogo = inject(MatDialog);
  private readonly sessao = inject(SessaoService);
  protected readonly tom = tom;

  protected readonly usuarios = signal<Usuario[]>([]);
  protected readonly total = signal(0);
  protected readonly pagina = signal(0);
  protected readonly modo = signal<'fechado' | 'novo' | 'editar' | 'senha'>('fechado');
  protected readonly selecionado = signal<Usuario | null>(null);
  protected readonly carteirasDe = signal<{ usuario: Usuario; resumos: ResumoCarteira[] } | null>(
    null,
  );
  protected readonly meuEmail = () => this.sessao.usuario()?.email;

  protected readonly busca = new FormControl('', { nonNullable: true });
  protected readonly form = inject(NonNullableFormBuilder).group({
    nome: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email]],
    papel: ['USER' as Papel],
    senha: ['', senhaForte],
    ativo: [true],
  });

  constructor() {
    this.busca.valueChanges
      .pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed(inject(DestroyRef)))
      .subscribe(() => {
        this.pagina.set(0);
        this.carregar();
      });
    this.carregar();
  }

  carregar(): void {
    this.api.usuarios({ busca: this.busca.value, page: this.pagina(), size: 20 }).subscribe({
      next: (p) => {
        this.usuarios.set(p.content);
        this.total.set(p.page.totalElements);
      },
      error: (e: unknown) => this.avisos.erro(e),
    });
  }

  protected mudarPagina(e: PageEvent): void {
    this.pagina.set(e.pageIndex);
    this.carregar();
  }

  protected podeSalvar(): boolean {
    const c = this.form.controls;
    switch (this.modo()) {
      case 'novo':
        return c.nome.valid && c.email.valid && c.senha.valid && c.senha.value !== '';
      case 'editar':
        return c.nome.valid && c.email.valid;
      case 'senha':
        return c.senha.valid && c.senha.value !== '';
      default:
        return false;
    }
  }

  protected novo(): void {
    this.selecionado.set(null);
    this.form.reset({ nome: '', email: '', papel: 'USER', senha: '', ativo: true });
    this.modo.set('novo');
  }

  protected editar(u: Usuario): void {
    this.selecionado.set(u);
    this.form.reset({ nome: u.nome, email: u.email, papel: u.papel, senha: '', ativo: u.ativo });
    this.modo.set('editar');
  }

  protected redefinirSenha(u: Usuario): void {
    this.selecionado.set(u);
    this.form.reset({ nome: u.nome, email: u.email, papel: u.papel, senha: '', ativo: u.ativo });
    this.modo.set('senha');
  }

  protected fechar(): void {
    this.modo.set('fechado');
    this.selecionado.set(null);
  }

  protected salvar(): void {
    if (!this.podeSalvar()) {
      return;
    }
    const v = this.form.getRawValue();
    const u = this.selecionado();
    const pedido =
      this.modo() === 'novo'
        ? this.api
            .criarUsuario({
              nome: v.nome.trim(),
              email: v.email.trim(),
              senha: v.senha,
              papel: v.papel,
            })
            .pipe(map(() => 'Usuário criado.'))
        : this.modo() === 'senha'
          ? this.api.definirSenha(u!.id, v.senha).pipe(map(() => 'Senha redefinida.'))
          : this.api
              .atualizarUsuario(u!.id, {
                nome: v.nome.trim(),
                email: v.email.trim(),
                ativo: v.ativo,
              })
              .pipe(map(() => 'Usuário atualizado.'));
    pedido.subscribe({
      next: (msg) => {
        this.avisos.sucesso(msg);
        this.fechar();
        this.carregar();
      },
      error: (e: unknown) => this.avisos.erro(e),
    });
  }

  protected trocarPapel(u: Usuario): void {
    const novo: Papel = u.papel === 'ADMIN' ? 'USER' : 'ADMIN';
    const dados: DadosConfirmacao = {
      titulo: 'Alterar perfil',
      mensagem: `Tornar ${u.nome} ${novo === 'ADMIN' ? 'ADMINISTRADOR (acesso total à plataforma)' : 'investidor'}?`,
      confirmar: 'Alterar perfil',
      perigo: novo === 'ADMIN',
    };
    this.dialogo
      .open(ConfirmarDialogo, { data: dados })
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.alterarPapel(u.id, novo)),
      )
      .subscribe({
        next: () => {
          this.avisos.sucesso('Perfil alterado.');
          this.carregar();
        },
        error: (e: unknown) => this.avisos.erro(e),
      });
  }

  protected verCarteiras(u: Usuario): void {
    this.api
      .carteirasDoUsuario(u.id)
      .pipe(
        switchMap((p) =>
          p.content.length ? forkJoin(p.content.map((c) => this.api.resumo(c.id))) : of([]),
        ),
      )
      .subscribe({
        next: (resumos) => this.carteirasDe.set({ usuario: u, resumos }),
        error: (e: unknown) => this.avisos.erro(e),
      });
  }
}
