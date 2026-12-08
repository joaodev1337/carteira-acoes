package br.com.vertice.carteira.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.vertice.carteira.carteira.Posicao;
import br.com.vertice.carteira.corretora.Cnpj;
import br.com.vertice.carteira.corretora.DadosCorretora;
import br.com.vertice.carteira.security.JwtProperties;
import br.com.vertice.carteira.usuario.Papel;
import br.com.vertice.carteira.usuario.PoliticaSenha;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@DisplayName("Regras simples: CNPJ, senha, paginação e configuração do JWT")
class RegrasSimplesTest {

  @ParameterizedTest
  @ValueSource(strings = {"02332886000104", "02.332.886/0001-04", "43815158000122"})
  void cnpjsValidos(String cnpj) {
    assertThat(Cnpj.valido(Cnpj.somenteDigitos(cnpj))).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"02332886000105", "11111111111111", "123", ""})
  void cnpjsInvalidos(String cnpj) {
    assertThat(Cnpj.valido(Cnpj.somenteDigitos(cnpj))).isFalse();
  }

  @Test
  void normalizaEFormataCnpj() {
    assertThat(Cnpj.normalizar("02.332.886/0001-04")).isEqualTo("02332886000104");
    assertThat(Cnpj.formatar("02332886000104")).isEqualTo("02.332.886/0001-04");
    assertThat(Cnpj.formatar("123")).isEqualTo("123");
    assertThat(Cnpj.somenteDigitos(null)).isEmpty();
    assertThat(Cnpj.valido(null)).isFalse();
    assertThatThrownBy(() -> Cnpj.normalizar("abc")).isInstanceOf(ApiException.class);
  }

  @Test
  void dadosDeCorretoraSaoCompletadosSemSobrescrever() {
    DadosCorretora a =
        new DadosCorretora(
            "1", "Razão A", null, null, null, null, null, null, null, null, null, "SP", null, null,
            null, "A");
    DadosCorretora b =
        new DadosCorretora(
            "1",
            "Razão B",
            "Fantasia B",
            "b@b",
            null,
            null,
            null,
            null,
            null,
            null,
            "Cidade",
            "RJ",
            null,
            "99",
            null,
            "B");
    DadosCorretora c = a.completarCom(b);
    assertThat(c.razaoSocial()).isEqualTo("Razão A");
    assertThat(c.nomeFantasia()).isEqualTo("Fantasia B");
    assertThat(c.uf()).isEqualTo("SP");
    assertThat(c.codigoCvm()).isEqualTo("99");
    assertThat(c.fonte()).isEqualTo("A");
    assertThat(a.completarCom(null)).isSameAs(a);
  }

  @ParameterizedTest
  @ValueSource(strings = {"Senha@Forte1", "Abcdef1!", "X9#yyyyy"})
  void senhasFortes(String senha) {
    assertThat(PoliticaSenha.valida(senha)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"senha", "SENHAFORTE1!", "senhaforte1!", "SenhaForte!", "SenhaForte1", "Ab1!"})
  void senhasFracas(String senha) {
    assertThat(PoliticaSenha.valida(senha)).isFalse();
    assertThat(PoliticaSenha.valida(null)).isFalse();
  }

  @Test
  void paginacaoTemTetoEOrdemPadrao() {
    Pageable grande = Paginas.normalizar(PageRequest.of(0, 5000), Sort.by("nome"));
    assertThat(grande.getPageSize()).isEqualTo(Paginas.TAMANHO_MAXIMO);
    assertThat(grande.getPageNumber()).isZero();
    assertThat(grande.getSort()).isEqualTo(Sort.by("nome"));
    assertThat(Paginas.normalizar(Pageable.unpaged(), Sort.by("x")).getPageSize()).isEqualTo(20);
    assertThat(Paginas.normalizar(null, Sort.by("x")).getPageSize()).isEqualTo(20);
    Pageable ordenado =
        Paginas.normalizar(PageRequest.of(1, 10, Sort.by("ticker")), Sort.by("nome"));
    assertThat(ordenado.getSort()).isEqualTo(Sort.by("ticker"));
  }

  @Test
  void jwtExigeSegredoLongoEPreencheValoresPadrao() {
    assertThatThrownBy(() -> new JwtProperties("curto", "x", Duration.ofMinutes(5)))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> new JwtProperties(null, "x", Duration.ofMinutes(5)))
        .isInstanceOf(IllegalStateException.class);
    JwtProperties p = new JwtProperties("x".repeat(40), " ", Duration.ZERO);
    assertThat(p.emissor()).isEqualTo("vertice-invest");
    assertThat(p.expiracao()).isEqualTo(Duration.ofMinutes(60));
    assertThat(new JwtProperties("x".repeat(40), null, null).expiracao()).hasMinutes(60);
  }

  @Test
  void papelGeraAutoridadeDoSpring() {
    assertThat(Papel.ADMIN.authority()).isEqualTo("ROLE_ADMIN");
    assertThat(Papel.USER.authority()).isEqualTo("ROLE_USER");
  }

  @Test
  void posicaoNaoFicaNegativa() {
    Posicao p = new Posicao(null, null);
    p.adicionar(new BigDecimal("2"));
    p.remover(new BigDecimal("1"));
    assertThat(p.getQuantidade()).isEqualByComparingTo("1");
    assertThatThrownBy(() -> p.remover(new BigDecimal("5")))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void fabricasDeErroUsamOStatusCerto() {
    assertThat(ApiException.conflito("A", "a").getStatus().value()).isEqualTo(409);
    assertThat(ApiException.proibido("A", "a").getStatus().value()).isEqualTo(403);
    assertThat(ApiException.servicoExterno("A", "a").getStatus().value()).isEqualTo(502);
    assertThat(ApiException.muitasRequisicoes("A", "a").getCodigo()).isEqualTo("A");
  }
}
