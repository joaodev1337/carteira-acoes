package br.com.vertice.carteira.integracao;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mede cada chamada a serviço externo (Módulo 13): timer {@code carteira.integracoes.chamadas} com
 * tags de serviço e resultado, e evento de log estruturado em caso de falha.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MonitorIntegracoes {

  private final MeterRegistry metricas;

  public <T> T executar(String servico, Supplier<T> chamada) {
    Timer.Sample amostra = Timer.start(metricas);
    String resultado = "sucesso";
    try {
      return chamada.get();
    } catch (RuntimeException e) {
      resultado = "falha";
      log.atWarn()
          .setMessage("integracao_falhou")
          .addKeyValue("integracao.servico", servico)
          .addKeyValue("erro.tipo", e.getClass().getSimpleName())
          .log();
      throw e;
    } finally {
      amostra.stop(
          Timer.builder("carteira.integracoes.chamadas")
              .description("Chamadas a APIs externas")
              .tag("servico", servico)
              .tag("resultado", resultado)
              .register(metricas));
    }
  }
}
