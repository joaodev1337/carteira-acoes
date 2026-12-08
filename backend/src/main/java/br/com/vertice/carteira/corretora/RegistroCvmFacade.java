package br.com.vertice.carteira.corretora;

import br.com.vertice.carteira.integracao.BrasilApiClient;
import br.com.vertice.carteira.integracao.BrasilApiClient.CorretoraCvm;
import br.com.vertice.carteira.integracao.CvmDadosClient;
import br.com.vertice.carteira.integracao.MonitorIntegracoes;
import feign.FeignException;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

/**
 * Fachada do registro de corretoras na CVM: BrasilAPI primeiro; se ela estiver fora do ar, lê o
 * cadastro oficial do Portal de Dados Abertos da CVM (ZIP com CSV).
 */
@Component
@RequiredArgsConstructor
public class RegistroCvmFacade {

  private static final long TAMANHO_MAXIMO_CSV = 20L * 1024 * 1024; // proteção contra zip bomb
  private static final String BOM = String.valueOf((char) 0xFEFF);
  private static final String BOM_UTF8_COMO_LATIN1 =
      new String(new char[] {(char) 0xEF, (char) 0xBB, (char) 0xBF});

  private final BrasilApiClient brasilApi;
  private final CvmDadosClient cvmDados;
  private final MonitorIntegracoes monitor;

  public Optional<DadosCorretora> consultar(String cnpj) {
    try {
      CorretoraCvm c = monitor.executar("brasilapi-cvm", () -> brasilApi.corretoraCvm(cnpj));
      return Optional.ofNullable(c).map(RegistroCvmFacade::converter);
    } catch (FeignException.NotFound e) {
      return Optional.empty();
    } catch (RuntimeException e) {
      return consultarDadosAbertos(cnpj);
    }
  }

  @Cacheable("cvm-corretoras")
  public List<DadosCorretora> listarCorretoras() {
    try {
      List<CorretoraCvm> todas = monitor.executar("brasilapi-cvm", brasilApi::corretorasCvm);
      return todas == null ? List.of() : todas.stream().map(RegistroCvmFacade::converter).toList();
    } catch (RuntimeException e) {
      return lerDadosAbertos().values().stream().toList();
    }
  }

  Optional<DadosCorretora> consultarDadosAbertos(String cnpj) {
    return Optional.ofNullable(lerDadosAbertos().get(cnpj));
  }

  private Map<String, DadosCorretora> lerDadosAbertos() {
    byte[] zip = monitor.executar("cvm-dados-abertos", cvmDados::cadastroIntermediarios);
    try {
      return lerCsvDoZip(zip);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static Map<String, DadosCorretora> lerCsvDoZip(byte[] zip) throws IOException {
    Map<String, DadosCorretora> porCnpj = new HashMap<>();
    try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry entrada;
      while ((entrada = zin.getNextEntry()) != null) {
        if (!"cad_intermed.csv".equalsIgnoreCase(entrada.getName())) {
          continue;
        }
        BufferedReader leitor =
            new BufferedReader(
                new InputStreamReader(
                    new LimitadoInputStream(zin, TAMANHO_MAXIMO_CSV), StandardCharsets.ISO_8859_1));
        String cabecalho = leitor.readLine();
        if (cabecalho == null) {
          break;
        }
        Map<String, Integer> col = indices(cabecalho.split(";", -1));
        String linha;
        while ((linha = leitor.readLine()) != null) {
          String[] v = linha.split(";", -1);
          String tipo = campo(v, col, "TP_PARTIC").toUpperCase(Locale.ROOT);
          if (!tipo.startsWith("CORRETORA")) {
            continue;
          }
          String cnpj = Cnpj.somenteDigitos(campo(v, col, "CNPJ"));
          String ddd = campo(v, col, "DDD_TEL");
          DadosCorretora d =
              new DadosCorretora(
                  cnpj,
                  campo(v, col, "DENOM_SOCIAL"),
                  campo(v, col, "DENOM_COMERC"),
                  campo(v, col, "EMAIL"),
                  (ddd + campo(v, col, "TEL")).trim(),
                  Cnpj.somenteDigitos(campo(v, col, "CEP")),
                  campo(v, col, "LOGRADOURO"),
                  null,
                  campo(v, col, "COMPL"),
                  campo(v, col, "BAIRRO"),
                  campo(v, col, "MUN"),
                  campo(v, col, "UF"),
                  null,
                  campo(v, col, "CD_CVM"),
                  campo(v, col, "SIT"),
                  "CVM_DADOS_ABERTOS");
          porCnpj.merge(cnpj, d, (antigo, novo) -> ativa(antigo) ? antigo : novo);
        }
        break;
      }
    }
    return porCnpj;
  }

  private static boolean ativa(DadosCorretora d) {
    return d.situacaoCvm() != null
        && d.situacaoCvm().toUpperCase(Locale.ROOT).contains("FUNCIONAMENTO");
  }

  private static Map<String, Integer> indices(String[] cabecalho) {
    Map<String, Integer> m = new HashMap<>();
    for (int i = 0; i < cabecalho.length; i++) {
      m.put(semBom(cabecalho[i]).trim(), i);
    }
    return m;
  }

  /**
   * O CSV da CVM é lido em ISO-8859-1; um BOM UTF-8 no início do arquivo chega como "ï»¿" e um BOM
   * já decodificado chega como U+FEFF. Os dois precisam sair do nome da primeira coluna.
   */
  static String semBom(String nome) {
    return nome.replace(BOM_UTF8_COMO_LATIN1, "").replace(BOM, "");
  }

  private static String campo(String[] valores, Map<String, Integer> col, String nome) {
    Integer i = col.get(nome);
    return i == null || i >= valores.length ? "" : valores[i].trim();
  }

  static DadosCorretora converter(CorretoraCvm c) {
    return new DadosCorretora(
        Cnpj.somenteDigitos(c.cnpj()),
        c.nomeSocial(),
        c.nomeComercial(),
        c.email(),
        c.telefone(),
        Cnpj.somenteDigitos(c.cep()),
        c.logradouro(),
        null,
        c.complemento(),
        c.bairro(),
        c.municipio(),
        c.uf(),
        null,
        c.codigoCvm(),
        c.status(),
        "BRASILAPI_CVM");
  }

  /** InputStream que interrompe a leitura acima de um limite (proteção contra zip bomb). */
  private static final class LimitadoInputStream extends java.io.FilterInputStream {
    private final long limite;
    private long lidos;

    LimitadoInputStream(java.io.InputStream in, long limite) {
      super(in);
      this.limite = limite;
    }

    @Override
    public int read() throws IOException {
      int b = super.read();
      if (b >= 0) {
        contar(1);
      }
      return b;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
      int n = super.read(b, off, len);
      if (n > 0) {
        contar(n);
      }
      return n;
    }

    @Override
    public void close() {
      // não fecha o ZipInputStream externo
    }

    private void contar(int n) throws IOException {
      lidos += n;
      if (lidos > limite) {
        throw new IOException("Arquivo da CVM maior que o limite permitido.");
      }
    }
  }
}
