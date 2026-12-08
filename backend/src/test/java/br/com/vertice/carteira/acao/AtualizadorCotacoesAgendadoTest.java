package br.com.vertice.carteira.acao;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import br.com.vertice.carteira.acao.AcaoDtos.AtualizacaoCotacoesResponse;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Atualização automática das cotações (a cada 15 min por padrão)")
class AtualizadorCotacoesAgendadoTest {

  @Test
  void cadaExecucaoAtualizaTodasAsAcoes() {
    AcaoService service = mock(AcaoService.class);
    given(service.atualizarTodas())
        .willReturn(new AtualizacaoCotacoesResponse(10, 9, 1, OffsetDateTime.now()));

    new AtualizadorCotacoesAgendado(service).atualizar();

    verify(service).atualizarTodas();
  }
}
