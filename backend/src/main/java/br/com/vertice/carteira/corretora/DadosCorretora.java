package br.com.vertice.carteira.corretora;

/** Dados cadastrais e de registro na CVM reunidos das fontes externas. */
public record DadosCorretora(
    String cnpj,
    String razaoSocial,
    String nomeFantasia,
    String email,
    String telefone,
    String cep,
    String logradouro,
    String numero,
    String complemento,
    String bairro,
    String cidade,
    String uf,
    String situacaoCadastral,
    String codigoCvm,
    String situacaoCvm,
    String fonte) {

  /** Preenche os campos vazios deste registro com os do outro. */
  public DadosCorretora completarCom(DadosCorretora outro) {
    if (outro == null) {
      return this;
    }
    return new DadosCorretora(
        cnpj,
        p(razaoSocial, outro.razaoSocial),
        p(nomeFantasia, outro.nomeFantasia),
        p(email, outro.email),
        p(telefone, outro.telefone),
        p(cep, outro.cep),
        p(logradouro, outro.logradouro),
        p(numero, outro.numero),
        p(complemento, outro.complemento),
        p(bairro, outro.bairro),
        p(cidade, outro.cidade),
        p(uf, outro.uf),
        p(situacaoCadastral, outro.situacaoCadastral),
        p(codigoCvm, outro.codigoCvm),
        p(situacaoCvm, outro.situacaoCvm),
        fonte);
  }

  private static String p(String atual, String alternativa) {
    return atual != null && !atual.isBlank() ? atual : alternativa;
  }
}
