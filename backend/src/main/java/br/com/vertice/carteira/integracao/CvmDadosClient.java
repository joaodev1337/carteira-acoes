package br.com.vertice.carteira.integracao;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/** Portal de Dados Abertos da CVM — cadastro de intermediários (arquivo ZIP com CSV). */
@FeignClient(name = "cvmDados", url = "${integracoes.cvm-dados.url}")
public interface CvmDadosClient {

  @GetMapping("/cad_intermed.zip")
  byte[] cadastroIntermediarios();
}
