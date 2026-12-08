package br.com.vertice.carteira.corretora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.CnpjWsClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Dados cadastrais da corretora: BrasilAPI, reserva CNPJ.ws e complemento pelo CEP")
class DadosCadastraisFacadeTest {

  private static final String CNPJ = "02332886000104";

  private final BrasilApiClient brasilApi = mock(BrasilApiClient.class);
  private final CnpjWsClient cnpjWs = mock(CnpjWsClient.class);
  private final DadosCadastraisFacade facade =
      new DadosCadastraisFacade(
          brasilApi, cnpjWs, new MonitorIntegracoes(new SimpleMeterRegistry()));

  private static BrasilApiClient.Cnpj cnpjBrasilApi(
      String razao, String cep, String logradouro, String municipio, String uf) {
    return new BrasilApiClient.Cnpj(
        CNPJ,
        razao,
        "XP",
        "ATIVA",
        "contato@xp.com",
        "1133334444",
        cep,
        logradouro,
        "1909",
        null,
        "Itaim",
        municipio,
        uf);
  }

  private static CnpjWsClient.Estabelecimento estabelecimento(
      String tipoLogradouro, String ddd, String telefone, boolean comCidadeEstado) {
    return new CnpjWsClient.Estabelecimento(
        "XP",
        "Ativa",
        tipoLogradouro,
        "Juscelino Kubitschek",
        "1909",
        null,
        "Itaim",
        "04543-907",
        "contato@xp.com",
        ddd,
        telefone,
        comCidadeEstado ? new CnpjWsClient.Cidade("São Paulo") : null,
        comCidadeEstado ? new CnpjWsClient.Estado("SP") : null);
  }

  @Test
  void brasilApiCompletaNaoPrecisaDeReservaNemDeCep() {
    given(brasilApi.cnpj(CNPJ))
        .willReturn(
            cnpjBrasilApi("XP INVESTIMENTOS CCTVM", "04543-907", "Av. JK", "São Paulo", "SP"));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.fonte()).isEqualTo("BRASILAPI_CNPJ");
    assertThat(d.cep()).isEqualTo("04543907");
    verify(cnpjWs, never()).cnpj(anyString());
    verify(brasilApi, never()).cep(anyString());
  }

  @Test
  void brasilApiSemEnderecoCompletaPeloCep() {
    given(brasilApi.cnpj(CNPJ))
        .willReturn(cnpjBrasilApi("XP INVESTIMENTOS CCTVM", "04543-907", null, null, null));
    given(brasilApi.cep("04543907"))
        .willReturn(new BrasilApiClient.Cep("04543907", "SP", "São Paulo", "Itaim Bibi", "Av. JK"));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.logradouro()).isEqualTo("Av. JK");
    assertThat(d.cidade()).isEqualTo("São Paulo");
    assertThat(d.uf()).isEqualTo("SP");
    assertThat(d.bairro()).isEqualTo("Itaim");
  }

  @Test
  void cepQueNaoRespondeMantemOsDadosQueJaExistem() {
    given(brasilApi.cnpj(CNPJ))
        .willReturn(cnpjBrasilApi("XP INVESTIMENTOS CCTVM", "04543907", null, "São Paulo", "SP"));
    given(brasilApi.cep("04543907")).willThrow(new IllegalStateException("fora do ar"));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.logradouro()).isNull();
    assertThat(d.cidade()).isEqualTo("São Paulo");
  }

  @Test
  void cepVazioOuNuloDaApiNaoAlteraNada() {
    given(brasilApi.cnpj(CNPJ))
        .willReturn(cnpjBrasilApi("XP INVESTIMENTOS CCTVM", "04543907", null, null, null));
    given(brasilApi.cep("04543907")).willReturn(null);

    assertThat(facade.consultar(CNPJ).orElseThrow().logradouro()).isNull();
  }

  @Test
  void cepInvalidoNemEConsultado() {
    given(brasilApi.cnpj(CNPJ))
        .willReturn(cnpjBrasilApi("XP INVESTIMENTOS CCTVM", "123", null, null, null));

    assertThat(facade.consultar(CNPJ)).isPresent();
    verify(brasilApi, never()).cep(anyString());
  }

  @Test
  void semCepNaoHaComoCompletarOEndereco() {
    given(brasilApi.cnpj(CNPJ))
        .willReturn(cnpjBrasilApi("XP INVESTIMENTOS CCTVM", null, null, null, null));

    assertThat(facade.consultar(CNPJ).orElseThrow().cep()).isNullOrEmpty();
    verify(brasilApi, never()).cep(anyString());
  }

  @Test
  void brasilApiForaDoArUsaOCnpjWsComEnderecoCompleto() {
    given(brasilApi.cnpj(CNPJ)).willThrow(new IllegalStateException("503"));
    given(cnpjWs.cnpj(CNPJ))
        .willReturn(
            new CnpjWsClient.Resposta(
                "XP INVESTIMENTOS CCTVM", estabelecimento("Avenida", "11", "33334444", true)));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.fonte()).isEqualTo("CNPJ_WS");
    assertThat(d.logradouro()).isEqualTo("Avenida Juscelino Kubitschek");
    assertThat(d.telefone()).isEqualTo("1133334444");
    assertThat(d.cidade()).isEqualTo("São Paulo");
    assertThat(d.uf()).isEqualTo("SP");
    verify(brasilApi, never()).cep(anyString());
  }

  @Test
  void cnpjWsSemTipoDeLogradouroSemDddECidadeCompletaPeloCep() {
    given(brasilApi.cnpj(CNPJ)).willReturn(null);
    given(cnpjWs.cnpj(CNPJ))
        .willReturn(
            new CnpjWsClient.Resposta(
                "XP INVESTIMENTOS CCTVM", estabelecimento(null, null, "33334444", false)));
    given(brasilApi.cep("04543907"))
        .willReturn(new BrasilApiClient.Cep("04543907", "SP", "São Paulo", "Itaim Bibi", "Av. JK"));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.logradouro()).isEqualTo("Juscelino Kubitschek");
    assertThat(d.telefone()).isEqualTo("33334444");
    assertThat(d.cidade()).isEqualTo("São Paulo");
    assertThat(d.uf()).isEqualTo("SP");
  }

  @Test
  void cnpjWsSemTelefoneDeixaOCampoVazio() {
    given(brasilApi.cnpj(CNPJ)).willReturn(cnpjBrasilApi(null, null, null, null, null));
    given(cnpjWs.cnpj(CNPJ))
        .willReturn(
            new CnpjWsClient.Resposta(
                "XP INVESTIMENTOS CCTVM", estabelecimento("Avenida", "11", null, true)));

    assertThat(facade.consultar(CNPJ).orElseThrow().telefone()).isNull();
  }

  @Test
  void cnpjWsSemEstabelecimentoDevolveSoARazaoSocial() {
    given(brasilApi.cnpj(CNPJ)).willThrow(new IllegalStateException("503"));
    given(cnpjWs.cnpj(CNPJ)).willReturn(new CnpjWsClient.Resposta("XP INVESTIMENTOS", null));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.razaoSocial()).isEqualTo("XP INVESTIMENTOS");
    assertThat(d.logradouro()).isNull();
    assertThat(d.fonte()).isEqualTo("CNPJ_WS");
  }

  @Test
  void asDuasFontesSemDadosDevolvemVazio() {
    given(brasilApi.cnpj(CNPJ)).willThrow(new IllegalStateException("503"));
    given(cnpjWs.cnpj(CNPJ)).willReturn(new CnpjWsClient.Resposta(null, null));

    assertThat(facade.consultar(CNPJ)).isEmpty();
  }

  @Test
  void asDuasFontesForaDoArDevolvemVazio() {
    given(brasilApi.cnpj(CNPJ)).willThrow(new IllegalStateException("503"));
    given(cnpjWs.cnpj(CNPJ)).willThrow(new IllegalStateException("429"));

    assertThat(facade.consultar(CNPJ)).isEmpty();
  }

  @Test
  void cnpjWsNuloDevolveVazio() {
    given(brasilApi.cnpj(CNPJ)).willReturn(null);
    given(cnpjWs.cnpj(CNPJ)).willReturn(null);

    assertThat(facade.consultar(CNPJ)).isEmpty();
  }
}
