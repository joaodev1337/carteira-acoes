package br.com.vertice.carteira.corretora;

import br.com.vertice.carteira.carteira.CarteiraRepository;
import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.common.Paginas;
import br.com.vertice.carteira.corretora.CorretoraDtos.CorretoraCvmResponse;
import br.com.vertice.carteira.corretora.CorretoraDtos.CorretoraRequest;
import br.com.vertice.carteira.corretora.CorretoraDtos.CorretoraResponse;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro de corretoras: só entra quem tem registro de corretora na CVM. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CorretoraService {

  private final CorretoraRepository repository;
  private final CarteiraRepository carteiraRepository;
  private final RegistroCvmFacade registroCvm;
  private final DadosCadastraisFacade dadosCadastrais;

  @Transactional
  public CorretoraResponse criar(CorretoraRequest request) {
    String cnpj = Cnpj.normalizar(request.cnpj());
    if (repository.existsByCnpj(cnpj)) {
      throw ApiException.conflito("CNPJ_DUPLICADO", "Já existe uma corretora com este CNPJ.");
    }
    DadosCorretora dados = consultarFontes(cnpj);
    Corretora c = new Corretora(cnpj, dados.razaoSocial());
    c.setNomeFantasia(dados.nomeFantasia());
    c.setEmail(dados.email());
    c.setTelefone(dados.telefone());
    c.setCep(dados.cep());
    c.setLogradouro(dados.logradouro());
    c.setNumero(dados.numero());
    c.setComplemento(dados.complemento());
    c.setBairro(dados.bairro());
    c.setCidade(dados.cidade());
    c.setUf(dados.uf() == null ? null : dados.uf().toUpperCase(Locale.ROOT));
    c.setSituacaoCadastral(dados.situacaoCadastral());
    c.setCodigoCvm(dados.codigoCvm());
    c.setSituacaoCvm(dados.situacaoCvm());
    c.setValidadaCvmEm(OffsetDateTime.now(ZoneOffset.UTC));
    Corretora salva = repository.save(c);
    log.atInfo()
        .setMessage("corretora_cadastrada")
        .addKeyValue("corretora.id", salva.getId())
        .addKeyValue("corretora.codigo_cvm", salva.getCodigoCvm())
        .log();
    return CorretoraResponse.de(salva);
  }

  @Transactional(readOnly = true)
  public CorretoraResponse consultarCnpj(String cnpjInformado) {
    String cnpj = Cnpj.normalizar(cnpjInformado);
    return repository
        .findByCnpj(cnpj)
        .map(CorretoraResponse::de)
        .orElseGet(() -> CorretoraResponse.previa(consultarFontes(cnpj)));
  }

  @Transactional(readOnly = true)
  public List<CorretoraCvmResponse> buscarNaCvm(String termo) {
    String t = termo == null ? "" : termo.trim().toLowerCase(Locale.ROOT);
    return registroCvm.listarCorretoras().stream()
        .filter(
            d ->
                t.isEmpty()
                    || (d.cnpj() + " " + d.razaoSocial() + " " + d.nomeFantasia())
                        .toLowerCase(Locale.ROOT)
                        .contains(t))
        .limit(50)
        .map(
            d ->
                new CorretoraCvmResponse(
                    d.cnpj(),
                    d.razaoSocial(),
                    d.nomeFantasia(),
                    d.codigoCvm(),
                    d.situacaoCvm(),
                    d.cidade(),
                    d.uf(),
                    repository.existsByCnpj(d.cnpj())))
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<CorretoraResponse> listar(String busca, Pageable pageable) {
    String termo = busca == null ? "" : busca.trim();
    return repository
        .buscar(termo, Paginas.normalizar(pageable, Sort.by("razaoSocial")))
        .map(CorretoraResponse::de);
  }

  @Transactional(readOnly = true)
  public CorretoraResponse buscar(Long id) {
    return CorretoraResponse.de(obterEntidade(id));
  }

  @Transactional
  public void excluir(Long id) {
    Corretora corretora = obterEntidade(id);
    if (carteiraRepository.existsByCorretoraId(id)) {
      throw ApiException.conflito(
          "CORRETORA_VINCULADA", "Não é possível excluir: existem carteiras nesta corretora.");
    }
    repository.delete(corretora);
  }

  @Transactional(readOnly = true)
  public Corretora obterEntidade(Long id) {
    return repository
        .findById(id)
        .orElseThrow(
            () ->
                ApiException.naoEncontrado(
                    "CORRETORA_NAO_ENCONTRADA", "Corretora não encontrada."));
  }

  private DadosCorretora consultarFontes(String cnpj) {
    DadosCorretora cvm =
        registroCvm
            .consultar(cnpj)
            .orElseThrow(
                () ->
                    ApiException.regraNegocio(
                        "CORRETORA_NAO_REGISTRADA_CVM",
                        "Este CNPJ não consta como corretora registrada na CVM."));
    return dadosCadastrais.consultar(cnpj).map(d -> d.completarCom(cvm)).orElse(cvm);
  }
}
