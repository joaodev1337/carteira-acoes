import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatTabsModule } from '@angular/material/tabs';
import { filter, switchMap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { AvisosService } from '../../core/avisos.service';
import { Corretora, CorretoraCvm } from '../../core/modelos';
import { Cabecalho, ConfirmarDialogo, DadosConfirmacao, Vazio } from '../../shared/componentes';
import { CnpjPipe } from '../../shared/formatos';

/** Corretoras (ADMIN): só entram as registradas na CVM; dados cadastrais vêm da Receita. */
@Component({
  selector: 'app-corretoras-admin',
  imports: [
    ReactiveFormsModule,
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatTabsModule,
    MatProgressBarModule,
    Cabecalho,
    Vazio,
    CnpjPipe,
  ],
  styles: `
    .previa {
      border: 1px solid var(--cor-borda);
      border-radius: 12px;
      padding: 16px;
      margin-top: 10px;
    }
    .previa dl {
      display: grid;
      grid-template-columns: 160px 1fr;
      gap: 6px 12px;
      margin: 12px 0;
      font-size: 0.9rem;
    }
    .previa dt {
      color: var(--cor-suave);
    }
    .previa dd {
      margin: 0;
    }
    .aba {
      padding-top: 16px;
    }
  `,
  template: `
    <app-cabecalho
      titulo="Corretoras"
      sobretitulo="Administração"
      subtitulo="Cadastre apenas instituições registradas na CVM. Dados cadastrais: BrasilAPI / CNPJ.ws."
    />

    <section class="cartao" style="margin-bottom: 18px">
      <mat-tab-group animationDuration="150ms" mat-stretch-tabs="false">
        <mat-tab label="Buscar na CVM">
          <div class="aba">
            <div class="barra-filtros">
              <mat-form-field>
                <mat-label>Nome da corretora (ex.: XP, BTG, Rico)</mat-label>
                <input matInput [formControl]="termo" (keydown.enter)="buscarCvm()" />
              </mat-form-field>
              <button
                mat-flat-button
                (click)="buscarCvm()"
                [disabled]="termo.value.trim().length < 2 || buscando()"
              >
                <mat-icon>travel_explore</mat-icon> Buscar
              </button>
            </div>
            @if (buscando()) {
              <mat-progress-bar mode="indeterminate" />
            }
            @if (resultadosCvm().length) {
              <div class="tabela-rolagem">
                <table class="tabela">
                  <thead>
                    <tr>
                      <th>Razão social</th>
                      <th>CNPJ</th>
                      <th>Código CVM</th>
                      <th>Situação</th>
                      <th>Cidade</th>
                      <th></th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (r of resultadosCvm(); track r.cnpj) {
                      <tr>
                        <td>
                          {{ r.nomeFantasia || r.razaoSocial }}
                          <div class="suave miudo">{{ r.razaoSocial }}</div>
                        </td>
                        <td>{{ r.cnpj | cnpj }}</td>
                        <td>{{ r.codigoCvm }}</td>
                        <td class="suave">{{ r.situacao }}</td>
                        <td class="suave">{{ r.cidade }}{{ r.uf ? '/' + r.uf : '' }}</td>
                        <td class="acoes-linha">
                          @if (r.cadastrada) {
                            <span class="etiqueta compra">Cadastrada</span>
                          } @else {
                            <button mat-stroked-button (click)="cadastrar(r.cnpj)">
                              <mat-icon>add</mat-icon> Cadastrar
                            </button>
                          }
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            } @else if (buscou() && !buscando()) {
              <app-vazio icone="search_off" titulo="Nada encontrado no cadastro da CVM" />
            }
          </div>
        </mat-tab>
        <mat-tab label="Consultar CNPJ">
          <div class="aba">
            <div class="barra-filtros">
              <mat-form-field>
                <mat-label>CNPJ</mat-label>
                <input
                  matInput
                  [formControl]="cnpj"
                  placeholder="00.000.000/0000-00"
                  (keydown.enter)="consultar()"
                />
              </mat-form-field>
              <button mat-flat-button (click)="consultar()" [disabled]="cnpj.invalid || buscando()">
                <mat-icon>manage_search</mat-icon> Consultar
              </button>
            </div>
            @if (previa(); as p) {
              <div class="previa">
                <strong>{{ p.nomeFantasia || p.razaoSocial }}</strong>
                <dl>
                  <dt>Razão social</dt>
                  <dd>{{ p.razaoSocial }}</dd>
                  <dt>CNPJ</dt>
                  <dd>{{ p.cnpj | cnpj }}</dd>
                  <dt>Situação (Receita)</dt>
                  <dd>{{ p.situacaoCadastral ?? '—' }}</dd>
                  <dt>Registro CVM</dt>
                  <dd>
                    {{
                      p.codigoCvm ? p.codigoCvm + ' · ' + (p.situacaoCvm ?? '') : 'Não registrada'
                    }}
                  </dd>
                  <dt>Endereço</dt>
                  <dd>
                    {{ p.logradouro }} {{ p.numero }} {{ p.bairro ? '— ' + p.bairro : '' }} ·
                    {{ p.cidade }}/{{ p.uf }}
                  </dd>
                  <dt>Contato</dt>
                  <dd>{{ p.email ?? '—' }} {{ p.telefone ? '· ' + p.telefone : '' }}</dd>
                </dl>
                <button mat-flat-button (click)="cadastrar(p.cnpj)">
                  <mat-icon>add</mat-icon> Cadastrar corretora
                </button>
              </div>
            }
          </div>
        </mat-tab>
      </mat-tab-group>
    </section>

    <section class="cartao">
      <h2>Corretoras cadastradas ({{ corretoras().length }})</h2>
      @if (corretoras().length === 0) {
        <app-vazio icone="domain_disabled" titulo="Nenhuma corretora cadastrada" />
      } @else {
        <div class="tabela-rolagem">
          <table class="tabela">
            <thead>
              <tr>
                <th>Corretora</th>
                <th>CNPJ</th>
                <th>CVM</th>
                <th>Cidade</th>
                <th>Validada em</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (c of corretoras(); track c.id) {
                <tr>
                  <td>
                    {{ c.nomeFantasia || c.razaoSocial }}
                    <div class="suave miudo">{{ c.razaoSocial }}</div>
                  </td>
                  <td>{{ c.cnpj | cnpj }}</td>
                  <td>{{ c.codigoCvm }}</td>
                  <td class="suave">{{ c.cidade }}{{ c.uf ? '/' + c.uf : '' }}</td>
                  <td class="suave">{{ c.validadaCvmEm | date: 'dd/MM/yyyy' }}</td>
                  <td class="acoes-linha">
                    <button
                      mat-icon-button
                      (click)="excluir(c)"
                      [attr.aria-label]="'Excluir ' + c.razaoSocial"
                    >
                      <mat-icon>delete</mat-icon>
                    </button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
})
export class CorretorasAdminPagina {
  private readonly api = inject(ApiService);
  private readonly avisos = inject(AvisosService);
  private readonly dialogo = inject(MatDialog);

  protected readonly termo = new FormControl('', { nonNullable: true });
  protected readonly cnpj = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/^\D*(\d\D*){14}$/)],
  });
  protected readonly corretoras = signal<Corretora[]>([]);
  protected readonly resultadosCvm = signal<CorretoraCvm[]>([]);
  protected readonly previa = signal<Corretora | null>(null);
  protected readonly buscando = signal(false);
  protected readonly buscou = signal(false);

  constructor() {
    this.carregar();
  }

  carregar(): void {
    this.api.corretoras({ size: 100 }).subscribe({
      next: (p) => this.corretoras.set(p.content),
      error: (e: unknown) => this.avisos.erro(e),
    });
  }

  protected buscarCvm(): void {
    const termo = this.termo.value.trim();
    if (termo.length < 2) {
      return;
    }
    this.buscando.set(true);
    this.api.buscarNaCvm(termo).subscribe({
      next: (r) => {
        this.resultadosCvm.set(r);
        this.buscando.set(false);
        this.buscou.set(true);
      },
      error: (e: unknown) => {
        this.buscando.set(false);
        this.avisos.erro(e);
      },
    });
  }

  protected consultar(): void {
    if (this.cnpj.invalid) {
      return;
    }
    this.buscando.set(true);
    this.previa.set(null);
    this.api.consultarCnpj(this.cnpj.value).subscribe({
      next: (c) => {
        this.previa.set(c);
        this.buscando.set(false);
      },
      error: (e: unknown) => {
        this.buscando.set(false);
        this.avisos.erro(e);
      },
    });
  }

  protected cadastrar(cnpj: string): void {
    this.api.cadastrarCorretora(cnpj).subscribe({
      next: (c) => {
        this.avisos.sucesso(`${c.nomeFantasia || c.razaoSocial} cadastrada.`);
        this.previa.set(null);
        this.resultadosCvm.update((lista) =>
          lista.map((r) => (r.cnpj === c.cnpj ? { ...r, cadastrada: true } : r)),
        );
        this.carregar();
      },
      error: (e: unknown) => this.avisos.erro(e),
    });
  }

  protected excluir(c: Corretora): void {
    const dados: DadosConfirmacao = {
      titulo: 'Excluir corretora',
      mensagem: `Excluir ${c.nomeFantasia || c.razaoSocial}? Não é possível excluir corretoras com carteiras.`,
      confirmar: 'Excluir',
      perigo: true,
    };
    this.dialogo
      .open(ConfirmarDialogo, { data: dados })
      .afterClosed()
      .pipe(
        filter(Boolean),
        switchMap(() => this.api.excluirCorretora(c.id!)),
      )
      .subscribe({
        next: () => {
          this.avisos.sucesso('Corretora excluída.');
          this.carregar();
        },
        error: (e: unknown) => this.avisos.erro(e),
      });
  }
}
