package br.com.vertice.carteira.common;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.Getter;

/** Carimbo de criação e atualização compartilhado pelas entidades. */
@Getter
@MappedSuperclass
public abstract class EntidadeAuditavel {

  @Column(name = "criado_em", nullable = false, updatable = false)
  private OffsetDateTime criadoEm;

  @Column(name = "atualizado_em", nullable = false)
  private OffsetDateTime atualizadoEm;

  @PrePersist
  void aoCriar() {
    OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
    criadoEm = agora;
    atualizadoEm = agora;
  }

  @PreUpdate
  void aoAtualizar() {
    atualizadoEm = OffsetDateTime.now(ZoneOffset.UTC);
  }
}
