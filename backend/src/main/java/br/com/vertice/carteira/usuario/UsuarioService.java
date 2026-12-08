package br.com.vertice.carteira.usuario;

import br.com.vertice.carteira.common.ApiException;
import br.com.vertice.carteira.common.Paginas;
import br.com.vertice.carteira.security.UsuarioAtual;
import br.com.vertice.carteira.usuario.UsuarioDtos.AlterarPapelRequest;
import br.com.vertice.carteira.usuario.UsuarioDtos.DefinirSenhaRequest;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioCreateRequest;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioResponse;
import br.com.vertice.carteira.usuario.UsuarioDtos.UsuarioUpdateRequest;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestão de usuários pelo administrador. */
@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioService {

  private final UsuarioRepository repository;
  private final PasswordEncoder passwordEncoder;
  private final UsuarioAtual usuarioAtual;

  @Transactional
  public Usuario registrar(String nome, String email, String senha, Papel papel) {
    String emailNormalizado = normalizarEmail(email);
    if (repository.existsByEmailIgnoreCase(emailNormalizado)) {
      throw ApiException.conflito("EMAIL_DUPLICADO", "Já existe um usuário com este e-mail.");
    }
    Usuario usuario =
        new Usuario(
            nome.trim(),
            emailNormalizado,
            passwordEncoder.encode(senha),
            papel == null ? Papel.USER : papel);
    Usuario salvo = repository.save(usuario);
    log.atInfo()
        .setMessage("usuario_criado")
        .addKeyValue("usuario.id", salvo.getId())
        .addKeyValue("usuario.papel", salvo.getPapel())
        .log();
    return salvo;
  }

  @Transactional
  public UsuarioResponse criar(UsuarioCreateRequest request) {
    return UsuarioResponse.de(
        registrar(request.nome(), request.email(), request.senha(), request.papel()));
  }

  @Transactional(readOnly = true)
  public Page<UsuarioResponse> listar(String busca, Pageable pageable) {
    String termo = busca == null ? "" : busca.trim();
    return repository
        .buscar(termo, Paginas.normalizar(pageable, Sort.by("nome")))
        .map(UsuarioResponse::de);
  }

  @Transactional(readOnly = true)
  public UsuarioResponse buscar(Long id) {
    return UsuarioResponse.de(obter(id));
  }

  @Transactional
  public UsuarioResponse atualizar(Long id, UsuarioUpdateRequest request) {
    Usuario usuario = obter(id);
    String email = normalizarEmail(request.email());
    if (repository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
      throw ApiException.conflito("EMAIL_DUPLICADO", "Já existe um usuário com este e-mail.");
    }
    if (!request.ativo()) {
      impedirAutoBloqueio(usuario, "Você não pode desativar a sua própria conta.");
      impedirSemAdministrador(usuario);
    }
    usuario.setNome(request.nome().trim());
    usuario.setEmail(email);
    usuario.setAtivo(request.ativo());
    return UsuarioResponse.de(usuario);
  }

  @Transactional
  public UsuarioResponse definirSenha(Long id, DefinirSenhaRequest request) {
    Usuario usuario = obter(id);
    usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
    return UsuarioResponse.de(usuario);
  }

  @Transactional
  public UsuarioResponse alterarPapel(Long id, AlterarPapelRequest request) {
    Usuario usuario = obter(id);
    if (request.papel() != Papel.ADMIN) {
      impedirAutoBloqueio(usuario, "Você não pode remover o seu próprio papel de administrador.");
      impedirSemAdministrador(usuario);
    }
    usuario.setPapel(request.papel());
    log.atInfo()
        .setMessage("papel_alterado")
        .addKeyValue("usuario.id", usuario.getId())
        .addKeyValue("usuario.papel", usuario.getPapel())
        .addKeyValue("alterado_por", usuarioAtual.id())
        .log();
    return UsuarioResponse.de(usuario);
  }

  @Transactional(readOnly = true)
  public Usuario obter(Long id) {
    return repository
        .findById(id)
        .orElseThrow(
            () -> ApiException.naoEncontrado("USUARIO_NAO_ENCONTRADO", "Usuário não encontrado."));
  }

  private void impedirAutoBloqueio(Usuario alvo, String mensagem) {
    if (alvo.getId().equals(usuarioAtual.id())) {
      throw ApiException.regraNegocio("OPERACAO_NAO_PERMITIDA", mensagem);
    }
  }

  private void impedirSemAdministrador(Usuario alvo) {
    if (alvo.isAdmin() && alvo.isAtivo() && repository.countByPapelAndAtivoTrue(Papel.ADMIN) <= 1) {
      throw ApiException.regraNegocio(
          "ULTIMO_ADMINISTRADOR", "A plataforma precisa de pelo menos um administrador ativo.");
    }
  }

  public static String normalizarEmail(String email) {
    return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
  }
}
