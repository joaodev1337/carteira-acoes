package br.com.vertice.carteira.acao;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Atualização periódica das cotações (ligada por padrão; desligue com
 * app.cotacoes.atualizacao-automatica=false).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.cotacoes.atualizacao-automatica", havingValue = "true")
public class AtualizadorCotacoesAgendado {

  private final AcaoService acaoService;

  @Scheduled(
      fixedDelayString = "${app.cotacoes.intervalo-atualizacao:PT15M}",
      initialDelayString = "${app.cotacoes.atraso-inicial:PT20S}")
  public void atualizar() {
    var resultado = acaoService.atualizarTodas();
    log.atInfo()
        .setMessage("cotacoes_atualizadas")
        .addKeyValue("total", resultado.total())
        .addKeyValue("atualizadas", resultado.atualizadas())
        .addKeyValue("falhas", resultado.falhas())
        .log();
  }
}
