package br.com.vertice.carteira.corretora;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.OffsetDateTime;

public final class CorretoraDtos {

  private CorretoraDtos() {}

  public record CorretoraRequest(
      @NotBlank
          @Pattern(regexp = Cnpj.REGEX, message = "CNPJ deve ter 14 dígitos, com ou sem máscara.")
          String cnpj) {}

  public record CorretoraResponse(
      Long id,
      String cnpj,
      String razaoSocial,
      String nomeFantasia,
      String email,
      String telefone,
      String cep,
      String logradouro,
      String numero,
      String complemento,
      String bairro,
      String cidade,
      String uf,
      String situacaoCadastral,
      String codigoCvm,
      String situacaoCvm,
      OffsetDateTime validadaCvmEm,
      OffsetDateTime criadoEm,
      OffsetDateTime atualizadoEm) {

    public static CorretoraResponse de(Corretora c) {
      return new CorretoraResponse(
          c.getId(),
          c.getCnpj(),
          c.getRazaoSocial(),
          c.getNomeFantasia(),
          c.getEmail(),
          c.getTelefone(),
          c.getCep(),
          c.getLogradouro(),
          c.getNumero(),
          c.getComplemento(),
          c.getBairro(),
          c.getCidade(),
          c.getUf(),
          c.getSituacaoCadastral(),
          c.getCodigoCvm(),
          c.getSituacaoCvm(),
          c.getValidadaCvmEm(),
          c.getCriadoEm(),
          c.getAtualizadoEm());
    }

    public static CorretoraResponse previa(DadosCorretora d) {
      return new CorretoraResponse(
          null,
          d.cnpj(),
          d.razaoSocial(),
          d.nomeFantasia(),
          d.email(),
          d.telefone(),
          d.cep(),
          d.logradouro(),
          d.numero(),
          d.complemento(),
          d.bairro(),
          d.cidade(),
          d.uf(),
          d.situacaoCadastral(),
          d.codigoCvm(),
          d.situacaoCvm(),
          null,
          null,
          null);
    }
  }

  /** Item da busca no cadastro da CVM. */
  public record CorretoraCvmResponse(
      String cnpj,
      String razaoSocial,
      String nomeFantasia,
      String codigoCvm,
      String situacao,
      String cidade,
      String uf,
      boolean cadastrada) {}
}
