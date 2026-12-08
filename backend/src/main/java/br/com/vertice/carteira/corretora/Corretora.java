package br.com.vertice.carteira.corretora;

import br.com.vertice.carteira.common.EntidadeAuditavel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "corretoras")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Corretora extends EntidadeAuditavel {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 14)
  private String cnpj;

  @Column(name = "razao_social", nullable = false)
  private String razaoSocial;

  @Column(name = "nome_fantasia")
  private String nomeFantasia;

  private String email;
  private String telefone;
  private String cep;
  private String logradouro;
  private String numero;
  private String complemento;
  private String bairro;
  private String cidade;
  private String uf;

  @Column(name = "situacao_cadastral")
  private String situacaoCadastral;

  @Column(name = "codigo_cvm")
  private String codigoCvm;

  @Column(name = "situacao_cvm")
  private String situacaoCvm;

  @Column(name = "validada_cvm_em")
  private OffsetDateTime validadaCvmEm;

  public Corretora(String cnpj, String razaoSocial) {
    this.cnpj = cnpj;
    this.razaoSocial = razaoSocial;
  }
}
