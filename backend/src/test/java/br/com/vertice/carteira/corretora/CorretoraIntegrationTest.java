package br.com.vertice.carteira.corretora;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.vertice.carteira.IntegracaoBase;
import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.CnpjWsClient;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

@DisplayName("Corretoras: validação na CVM, dados da Receita e reservas")
class CorretoraIntegrationTest extends IntegracaoBase {

  static final String XP = "02332886000104";
  static final String BTG = "43815158000122";

  private String admin;

  @BeforeEach
  void preparar() throws Exception {
    admin = tokenAdmin();
  }

  static BrasilApiClient.CorretoraCvm cvm(String cnpj, String nome) {
    return new BrasilApiClient.CorretoraCvm(
        cnpj,
        nome,
        nome + " Comercial",
        "EM FUNCIONAMENTO NORMAL",
        "contato@corretora.com",
        "1130000000",
        "22250911",
        "RJ",
        "RIO DE JANEIRO",
        "BOTAFOGO",
        "SALA 1",
        "PRAIA BOTAFOGO 501",
        "3247");
  }

  private long criar(String cnpj) throws Exception {
    return ler(mvc.perform(
                post("/api/corretoras")
                    .header("Authorization", bearer(admin))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo(Map.of("cnpj", cnpj))))
            .andExpect(status().isCreated())
            .andReturn())
        .get("id")
        .asLong();
  }

  @Test
  void cadastraCorretoraRegistradaNaCvmComDadosDaReceita() throws Exception {
    given(brasilApi.corretoraCvm(XP)).willReturn(cvm(XP, "XP INVESTIMENTOS CCTVM S.A."));
    given(brasilApi.cnpj(XP))
        .willReturn(
            new BrasilApiClient.Cnpj(
                XP,
                "XP INVESTIMENTOS CCTVM S/A",
                "XP INVESTIMENTOS",
                "ATIVA",
                null,
                "4003",
                "22250911",
                "PRAIA DE BOTAFOGO",
                "501",
                "BLOCO I",
                "BOTAFOGO",
                "RIO DE JANEIRO",
                "rj"));
    mvc.perform(
            post("/api/corretoras")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("cnpj", "02.332.886/0001-04"))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.cnpj").value(XP))
        .andExpect(jsonPath("$.razaoSocial").value("XP INVESTIMENTOS CCTVM S/A"))
        .andExpect(jsonPath("$.uf").value("RJ"))
        .andExpect(jsonPath("$.email").value("contato@corretora.com"))
        .andExpect(jsonPath("$.codigoCvm").value("3247"))
        .andExpect(jsonPath("$.situacaoCadastral").value("ATIVA"));
  }

  @Test
  void cnpjQueNaoEhCorretoraDevolve422() throws Exception {
    given(brasilApi.corretoraCvm("33000167000101")).willThrow(naoEncontrado());
    mvc.perform(
            post("/api/corretoras")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("cnpj", "33000167000101"))))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.codigo").value("CORRETORA_NAO_REGISTRADA_CVM"));
  }

  @Test
  void cnpjComDigitoErradoDevolve400() throws Exception {
    mvc.perform(
            post("/api/corretoras")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("cnpj", "02332886000199"))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.codigo").value("CNPJ_INVALIDO"));
  }

  @Test
  void cnpjDuplicadoDevolve409() throws Exception {
    given(brasilApi.corretoraCvm(XP)).willReturn(cvm(XP, "XP"));
    given(brasilApi.cnpj(XP)).willThrow(indisponivel());
    given(cnpjWs.cnpj(XP)).willThrow(indisponivel());
    criar(XP);
    mvc.perform(
            post("/api/corretoras")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(Map.of("cnpj", XP))))
        .andExpect(status().isConflict());
  }

  @Test
  void receitaForaDoArUsaCnpjWsECompletaEnderecoPeloCep() throws Exception {
    given(brasilApi.corretoraCvm(BTG)).willReturn(cvm(BTG, "BTG PACTUAL CTVM"));
    given(brasilApi.cnpj(BTG)).willThrow(indisponivel());
    given(cnpjWs.cnpj(BTG))
        .willReturn(
            new CnpjWsClient.Resposta(
                "BTG PACTUAL CTVM S.A.",
                new CnpjWsClient.Estabelecimento(
                    "BTG",
                    "Ativa",
                    null,
                    null,
                    "3477",
                    null,
                    null,
                    "04538133",
                    null,
                    "11",
                    "33832000",
                    null,
                    null)));
    given(brasilApi.cep("04538133"))
        .willReturn(
            new BrasilApiClient.Cep("04538133", "SP", "São Paulo", "Itaim Bibi", "Av. Faria Lima"));
    mvc.perform(get("/api/corretoras/cnpj/" + BTG).header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").isEmpty())
        .andExpect(jsonPath("$.razaoSocial").value("BTG PACTUAL CTVM S.A."))
        .andExpect(jsonPath("$.logradouro").value("Av. Faria Lima"))
        .andExpect(jsonPath("$.cidade").value("São Paulo"))
        .andExpect(jsonPath("$.telefone").value("1133832000"));
  }

  @Test
  void brasilApiForaDoArUsaDadosAbertosDaCvm() throws Exception {
    given(brasilApi.corretoraCvm(XP)).willThrow(indisponivel());
    given(cvmDados.cadastroIntermediarios()).willReturn(zipCvm());
    given(brasilApi.cnpj(XP)).willThrow(indisponivel());
    given(cnpjWs.cnpj(XP)).willThrow(indisponivel());
    mvc.perform(get("/api/corretoras/cnpj/" + XP).header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.razaoSocial").value("XP INVESTIMENTOS CCTVM S.A."))
        .andExpect(jsonPath("$.codigoCvm").value("3247"))
        .andExpect(jsonPath("$.situacaoCvm").value("EM FUNCIONAMENTO NORMAL"));
  }

  @Test
  void buscaNoCadastroDaCvm() throws Exception {
    given(brasilApi.corretorasCvm())
        .willReturn(List.of(cvm(XP, "XP INVESTIMENTOS"), cvm(BTG, "BTG PACTUAL")));
    mvc.perform(
            get("/api/corretoras/cvm").param("busca", "btg").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].cnpj").value(BTG))
        .andExpect(jsonPath("$[0].cadastrada").value(false));
  }

  @Test
  void buscaNaCvmComBrasilApiForaUsaDadosAbertos() throws Exception {
    given(brasilApi.corretorasCvm()).willThrow(indisponivel());
    given(cvmDados.cadastroIntermediarios()).willReturn(zipCvm());
    mvc.perform(get("/api/corretoras/cvm").header("Authorization", bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1));
  }

  @Test
  void listaConsultaEExcluiCorretora() throws Exception {
    given(brasilApi.corretoraCvm(XP)).willReturn(cvm(XP, "XP INVESTIMENTOS"));
    given(brasilApi.cnpj(XP)).willThrow(indisponivel());
    given(cnpjWs.cnpj(XP)).willThrow(indisponivel());
    long id = criar(XP);
    String investidor = novoInvestidor().token();
    mvc.perform(
            get("/api/corretoras").param("busca", "xp").header("Authorization", bearer(investidor)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(id));
    mvc.perform(get("/api/corretoras/" + id).header("Authorization", bearer(investidor)))
        .andExpect(status().isOk());
    mvc.perform(delete("/api/corretoras/" + id).header("Authorization", bearer(admin)))
        .andExpect(status().isNoContent());
    mvc.perform(get("/api/corretoras/" + id).header("Authorization", bearer(admin)))
        .andExpect(status().isNotFound());
  }

  static byte[] zipCvm() throws Exception {
    String csv =
        "TP_PARTIC;CNPJ;DENOM_SOCIAL;DENOM_COMERC;DT_REG;DT_CANCEL;MOTIVO_CANCEL;SIT;DT_INI_SIT;CD_CVM;SETOR_ATIV;CONTROLE_ACIONARIO;VL_PATRIM_LIQ;DT_PATRIM_LIQ;TP_ENDER;LOGRADOURO;COMPL;BAIRRO;MUN;UF;PAIS;CEP;DDD_TEL;TEL;DDD_FAX;FAX;EMAIL;SITE_WEB\n"
            + "CORRETORAS;02.332.886/0001-04;XP INVESTIMENTOS CCTVM S.A.;XP INVESTIMENTOS;1997-12-05;;;EM FUNCIONAMENTO NORMAL;1998-02-10;3247;;;;;;PRAIA BOTAFOGO 501;BLOCO I;BOTAFOGO;RIO DE JANEIRO;RJ;BRASIL;22250-911;21;40033710;;;ri@xp.com;\n"
            + "DISTRIBUIDORAS;11.111.111/0001-11;OUTRA DTVM;;;;;EM FUNCIONAMENTO NORMAL;;9999;;;;;;;;;;SP;;;;;;;;\n";
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry("cad_intermed_resp.csv"));
      zip.write("ignorado".getBytes(StandardCharsets.ISO_8859_1));
      zip.closeEntry();
      zip.putNextEntry(new ZipEntry("cad_intermed.csv"));
      zip.write(csv.getBytes(StandardCharsets.ISO_8859_1));
      zip.closeEntry();
    }
    return bytes.toByteArray();
  }
}
