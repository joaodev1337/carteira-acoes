// Casos de teste da regra controller-returns-entity (rodar: semgrep --test semgrep-rules/)
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ExemploController {

  // ruleid: controller-returns-entity
  public Usuario buscarUsuario(Long id) {
    return null;
  }

  // ruleid: controller-returns-entity
  public ResponseEntity<Carteira> buscarCarteira(Long id) {
    return null;
  }

  // ruleid: controller-returns-entity
  public List<Operacao> listarOperacoes() {
    return null;
  }

  // ok: controller-returns-entity
  public UsuarioResponse buscarDto(Long id) {
    return null;
  }

  // ok: controller-returns-entity
  public ResponseEntity<CarteiraResponse> buscarCarteiraDto(Long id) {
    return null;
  }

  // ok: controller-returns-entity
  private Usuario auxiliarInterno() {
    return null;
  }
}

class ServicoQualquer {
  // ok: controller-returns-entity
  public Usuario naoEhController() {
    return null;
  }
}
