package br.com.vertice.carteira.corretora;

import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.CnpjWsClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Fachada dos dados cadastrais (Receita Federal): BrasilAPI, com CNPJ.ws como reserva, e
 * complemento de endereço pelo CEP (BrasilAPI CEP v2).
 */
@Component
@RequiredArgsConstructor
public class DadosCadastraisFacade {

  private final BrasilApiClient brasilApi;
  private final CnpjWsClient cnpjWs;
  private final MonitorIntegracoes monitor;

  public Optional<DadosCorretora> consultar(String cnpj) {
    Optional<DadosCorretora> dados = viaBrasilApi(cnpj).or(() -> viaCnpjWs(cnpj));
    return dados.map(this::completarEndereco);
  }

  private Optional<DadosCorretora> viaBrasilApi(String cnpj) {
    try {
      BrasilApiClient.Cnpj c = monitor.executar("brasilapi-cnpj", () -> brasilApi.cnpj(cnpj));
      if (c == null || c.razaoSocial() == null) {
        return Optional.empty();
      }
      return Optional.of(
          new DadosCorretora(
              cnpj,
              c.razaoSocial(),
              c.nomeFantasia(),
              c.email(),
              c.telefone(),
              Cnpj.somenteDigitos(c.cep()),
              c.logradouro(),
              c.numero(),
              c.complemento(),
              c.bairro(),
              c.municipio(),
              c.uf(),
              c.situacaoCadastral(),
              null,
              null,
              "BRASILAPI_CNPJ"));
    } catch (RuntimeException e) {
      return Optional.empty();
    }
  }

  private Optional<DadosCorretora> viaCnpjWs(String cnpj) {
    try {
      CnpjWsClient.Resposta r = monitor.executar("cnpj-ws", () -> cnpjWs.cnpj(cnpj));
      if (r == null || r.razaoSocial() == null) {
        return Optional.empty();
      }
      CnpjWsClient.Estabelecimento e = r.estabelecimento();
      if (e == null) {
        return Optional.of(
            new DadosCorretora(
                cnpj,
                r.razaoSocial(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                "CNPJ_WS"));
      }
      String logradouro =
          e.tipoLogradouro() == null ? e.logradouro() : e.tipoLogradouro() + " " + e.logradouro();
      String telefone =
          e.telefone1() == null ? null : (e.ddd1() == null ? "" : e.ddd1()) + e.telefone1();
      return Optional.of(
          new DadosCorretora(
              cnpj,
              r.razaoSocial(),
              e.nomeFantasia(),
              e.email(),
              telefone,
              Cnpj.somenteDigitos(e.cep()),
              logradouro,
              e.numero(),
              e.complemento(),
              e.bairro(),
              e.cidade() == null ? null : e.cidade().nome(),
              e.estado() == null ? null : e.estado().sigla(),
              e.situacaoCadastral(),
              null,
              null,
              "CNPJ_WS"));
    } catch (RuntimeException ex) {
      return Optional.empty();
    }
  }

  private DadosCorretora completarEndereco(DadosCorretora d) {
    boolean faltaEndereco = d.logradouro() == null || d.cidade() == null || d.uf() == null;
    if (!faltaEndereco || d.cep() == null || d.cep().length() != 8) {
      return d;
    }
    try {
      BrasilApiClient.Cep cep = monitor.executar("brasilapi-cep", () -> brasilApi.cep(d.cep()));
      if (cep == null) {
        return d;
      }
      return d.completarCom(
          new DadosCorretora(
              d.cnpj(),
              null,
              null,
              null,
              null,
              d.cep(),
              cep.street(),
              null,
              null,
              cep.neighborhood(),
              cep.city(),
              cep.state(),
              null,
              null,
              null,
              "BRASILAPI_CEP"));
    } catch (RuntimeException e) {
      return d;
    }
  }
}
