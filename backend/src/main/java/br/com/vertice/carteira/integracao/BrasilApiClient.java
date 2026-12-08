package br.com.vertice.carteira.integracao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** BrasilAPI — CNPJ (Receita), CEP e cadastro de corretoras da CVM (https://brasilapi.com.br). */
@FeignClient(name = "brasilApi", url = "${integracoes.brasil-api.url}")
public interface BrasilApiClient {

  @GetMapping("/cnpj/v1/{cnpj}")
  Cnpj cnpj(@PathVariable("cnpj") String cnpj);

  @GetMapping("/cep/v2/{cep}")
  Cep cep(@PathVariable("cep") String cep);

  @GetMapping("/cvm/corretoras/v1")
  List<CorretoraCvm> corretorasCvm();

  @GetMapping("/cvm/corretoras/v1/{cnpj}")
  CorretoraCvm corretoraCvm(@PathVariable("cnpj") String cnpj);

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Cnpj(
      String cnpj,
      @JsonProperty("razao_social") String razaoSocial,
      @JsonProperty("nome_fantasia") String nomeFantasia,
      @JsonProperty("descricao_situacao_cadastral") String situacaoCadastral,
      String email,
      @JsonProperty("ddd_telefone_1") String telefone,
      String cep,
      String logradouro,
      String numero,
      String complemento,
      String bairro,
      String municipio,
      String uf) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record Cep(String cep, String state, String city, String neighborhood, String street) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  record CorretoraCvm(
      String cnpj,
      @JsonProperty("nome_social") String nomeSocial,
      @JsonProperty("nome_comercial") String nomeComercial,
      String status,
      String email,
      String telefone,
      String cep,
      String uf,
      String municipio,
      String bairro,
      String complemento,
      String logradouro,
      @JsonProperty("codigo_cvm") String codigoCvm) {}
}
