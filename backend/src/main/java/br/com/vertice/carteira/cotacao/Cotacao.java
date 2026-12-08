package br.com.vertice.carteira.cotacao;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Cotação obtida de um provedor (Brapi, Twelve Data ou simulador). */
public record Cotacao(
    String ticker, String nomeEmpresa, BigDecimal preco, OffsetDateTime dataHora, String fonte) {}
