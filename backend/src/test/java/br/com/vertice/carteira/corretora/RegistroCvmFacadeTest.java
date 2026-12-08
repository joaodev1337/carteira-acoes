package br.com.vertice.carteira.corretora;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.BrasilApiClient.CorretoraCvm;
import br.com.vertice.carteira.integracao.CvmDadosClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import feign.FeignException;
import feign.Request;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Registro na CVM: BrasilAPI e reserva pelos dados abertos (ZIP com CSV)")
class RegistroCvmFacadeTest {

  private static final String CNPJ = "02332886000104";
  private static final String BOM_UTF8 =
      new String(new char[] {(char) 0xEF, (char) 0xBB, (char) 0xBF});
  private static final String CABECALHO =
      BOM_UTF8
          + "CNPJ;DENOM_SOCIAL;DENOM_COMERC;TP_PARTIC;SIT;CD_CVM;DDD_TEL;TEL;EMAIL;CEP;LOGRADOURO;"
          + "COMPL;BAIRRO;MUN;UF";

  private final BrasilApiClient brasilApi = mock(BrasilApiClient.class);
  private final CvmDadosClient cvmDados = mock(CvmDadosClient.class);
  private final RegistroCvmFacade facade =
      new RegistroCvmFacade(brasilApi, cvmDados, new MonitorIntegracoes(new SimpleMeterRegistry()));

  private static CorretoraCvm corretoraCvm() {
    return new CorretoraCvm(
        "02.332.886/0001-04",
        "XP INVESTIMENTOS CCTVM S.A.",
        "XP",
        "EM FUNCIONAMENTO NORMAL",
        "contato@xp.com",
        "1133334444",
        "04543-907",
        "SP",
        "SAO PAULO",
        "ITAIM",
        null,
        "AV JK",
        "3247");
  }

  private static byte[] zip(Map<String, String> arquivos) throws IOException {
    ByteArrayOutputStream saida = new ByteArrayOutputStream();
    try (ZipOutputStream zout = new ZipOutputStream(saida)) {
      for (var arquivo : arquivos.entrySet()) {
        zout.putNextEntry(new ZipEntry(arquivo.getKey()));
        zout.write(arquivo.getValue().getBytes(StandardCharsets.ISO_8859_1));
        zout.closeEntry();
      }
    }
    return saida.toByteArray();
  }

  private static String linha(String cnpj, String nome, String tipo, String situacao) {
    return cnpj
        + ";"
        + nome
        + ";NOME COMERCIAL;"
        + tipo
        + ";"
        + situacao
        + ";1234;11;33334444;a@b.com;04543-907;AV JK;;ITAIM;SAO PAULO;SP";
  }

  private static FeignException.NotFound naoEncontrado() {
    Request req =
        Request.create(
            Request.HttpMethod.GET, "/cvm", Map.of(), null, StandardCharsets.UTF_8, null);
    return new FeignException.NotFound("404", req, null, Map.of());
  }

  @Test
  void consultaPelaBrasilApi() {
    given(brasilApi.corretoraCvm(CNPJ)).willReturn(corretoraCvm());

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.cnpj()).isEqualTo(CNPJ);
    assertThat(d.cep()).isEqualTo("04543907");
    assertThat(d.codigoCvm()).isEqualTo("3247");
    assertThat(d.fonte()).isEqualTo("BRASILAPI_CVM");
    verify(cvmDados, never()).cadastroIntermediarios();
  }

  @Test
  void brasilApiSemRespostaDevolveVazio() {
    given(brasilApi.corretoraCvm(CNPJ)).willReturn(null);

    assertThat(facade.consultar(CNPJ)).isEmpty();
  }

  @Test
  void cnpjQueNaoEstaNaCvmDevolveVazioSemIrAosDadosAbertos() {
    given(brasilApi.corretoraCvm(CNPJ)).willThrow(naoEncontrado());

    assertThat(facade.consultar(CNPJ)).isEmpty();
    verify(cvmDados, never()).cadastroIntermediarios();
  }

  @Test
  void brasilApiForaDoArLeOsDadosAbertosDaCvm() throws IOException {
    given(brasilApi.corretoraCvm(CNPJ)).willThrow(new IllegalStateException("503"));
    given(cvmDados.cadastroIntermediarios())
        .willReturn(
            zip(
                Map.of(
                    "cad_intermed.csv",
                    CABECALHO
                        + "\n"
                        + linha(
                            "02.332.886/0001-04",
                            "XP INVESTIMENTOS",
                            "CORRETORAS",
                            "EM FUNCIONAMENTO NORMAL"))));

    DadosCorretora d = facade.consultar(CNPJ).orElseThrow();

    assertThat(d.razaoSocial()).isEqualTo("XP INVESTIMENTOS");
    assertThat(d.telefone()).isEqualTo("1133334444");
    assertThat(d.fonte()).isEqualTo("CVM_DADOS_ABERTOS");
  }

  @Test
  void listaCorretorasPelaBrasilApi() {
    given(brasilApi.corretorasCvm()).willReturn(List.of(corretoraCvm()));

    assertThat(facade.listarCorretoras()).extracting(DadosCorretora::cnpj).containsExactly(CNPJ);
  }

  @Test
  void listaNulaDaBrasilApiViraListaVazia() {
    given(brasilApi.corretorasCvm()).willReturn(null);

    assertThat(facade.listarCorretoras()).isEmpty();
  }

  @Test
  void listaComBrasilApiForaDoArUsaOsDadosAbertos() throws IOException {
    given(brasilApi.corretorasCvm()).willThrow(new IllegalStateException("503"));
    given(cvmDados.cadastroIntermediarios())
        .willReturn(
            zip(
                Map.of(
                    "cad_intermed.csv",
                    CABECALHO
                        + "\n"
                        + linha("02332886000104", "XP", "CORRETORAS", "EM FUNCIONAMENTO NORMAL"))));

    assertThat(facade.listarCorretoras()).hasSize(1);
  }

  @Test
  void csvIgnoraOutrosArquivosEOutrosTiposDeParticipante() throws IOException {
    byte[] arquivo =
        zip(
            new java.util.LinkedHashMap<>(
                Map.of(
                    "leia-me.txt",
                    "ignorar",
                    "cad_intermed.csv",
                    CABECALHO
                        + "\n"
                        + linha("11111111000111", "BANCO X", "BANCOS", "EM FUNCIONAMENTO NORMAL")
                        + "\n"
                        + linha("02332886000104", "XP", "CORRETORAS", "EM FUNCIONAMENTO NORMAL"))));

    Map<String, DadosCorretora> lidas = RegistroCvmFacade.lerCsvDoZip(arquivo);

    assertThat(lidas).containsOnlyKeys("02332886000104");
  }

  @Test
  void cnpjRepetidoPrefereORegistroEmFuncionamento() throws IOException {
    String csv =
        CABECALHO
            + "\n"
            + linha("02332886000104", "XP ANTIGA", "CORRETORAS", "CANCELADA")
            + "\n"
            + linha("02332886000104", "XP ATUAL", "CORRETORAS", "EM FUNCIONAMENTO NORMAL")
            + "\n"
            + linha("02332886000104", "XP OUTRA", "CORRETORAS", "CANCELADA");

    DadosCorretora d =
        RegistroCvmFacade.lerCsvDoZip(zip(Map.of("cad_intermed.csv", csv))).get("02332886000104");

    assertThat(d.razaoSocial()).isEqualTo("XP ATUAL");
  }

  @Test
  void registroSemSituacaoNaoContaComoAtivo() throws IOException {
    String csv =
        "CNPJ;DENOM_SOCIAL;TP_PARTIC\n"
            + "02332886000104;XP 1;CORRETORAS\n"
            + "02332886000104;XP 2;CORRETORAS";

    DadosCorretora d =
        RegistroCvmFacade.lerCsvDoZip(zip(Map.of("cad_intermed.csv", csv))).get("02332886000104");

    assertThat(d.razaoSocial()).isEqualTo("XP 2");
    assertThat(d.situacaoCvm()).isEmpty();
    assertThat(d.email()).isEmpty();
  }

  @Test
  void linhaCurtaDeixaOsCamposQueFaltamVazios() throws IOException {
    String csv = CABECALHO + "\n02332886000104;XP;NOME;CORRETORAS";

    DadosCorretora d =
        RegistroCvmFacade.lerCsvDoZip(zip(Map.of("cad_intermed.csv", csv))).get("02332886000104");

    assertThat(d.uf()).isEmpty();
  }

  @Test
  void csvVazioOuZipSemOArquivoDevolveMapaVazio() throws IOException {
    assertThat(RegistroCvmFacade.lerCsvDoZip(zip(Map.of("cad_intermed.csv", "")))).isEmpty();
    assertThat(RegistroCvmFacade.lerCsvDoZip(zip(Map.of("outro.csv", CABECALHO)))).isEmpty();
  }

  @Test
  void arquivoGiganteEInterrompidoProtecaoContraZipBomb() throws IOException {
    String enorme = CABECALHO + "\n" + "x".repeat(21 * 1024 * 1024);
    given(brasilApi.corretoraCvm(CNPJ)).willThrow(new IllegalStateException("503"));
    given(cvmDados.cadastroIntermediarios()).willReturn(zip(Map.of("cad_intermed.csv", enorme)));

    assertThatThrownBy(() -> facade.consultar(CNPJ))
        .isInstanceOf(UncheckedIOException.class)
        .hasMessageContaining("limite");
  }
}
