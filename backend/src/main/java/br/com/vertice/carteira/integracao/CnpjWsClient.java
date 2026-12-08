package br.com.vertice.carteira.integracao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** CNPJ.ws (API pública) — reserva para dados cadastrais quando a BrasilAPI falha. */
@FeignClient(name = "cnpjWs", url = "${integracoes.cnpj-ws.url}")
public interface CnpjWsClient {

  @GetMapping("/cnpj/{cnpj}")
  Resposta cnpj(@PathVariable("cnpj") String cnpj);

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Resposta(
      @JsonProperty("razao_social") String razaoSocial, Estabelecimento estabelecimento) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Estabelecimento(
      @JsonProperty("nome_fantasia") String nomeFantasia,
      @JsonProperty("situacao_cadastral") String situacaoCadastral,
      @JsonProperty("tipo_logradouro") String tipoLogradouro,
      String logradouro,
      String numero,
      String complemento,
      String bairro,
      String cep,
      String email,
      String ddd1,
      String telefone1,
      Cidade cidade,
      Estado estado) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Cidade(String nome) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Estado(String sigla) {}
}
