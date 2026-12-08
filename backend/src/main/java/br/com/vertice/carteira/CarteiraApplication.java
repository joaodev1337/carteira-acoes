package br.com.vertice.carteira;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Vértice Invest — Carteira de Ações.
 *
 * <p>Autor: João Augusto.
 */
@SpringBootApplication
@EnableCaching
@EnableScheduling
@EnableFeignClients
@ConfigurationPropertiesScan
@EnableSpringDataWebSupport(
    pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class CarteiraApplication {

  public static void main(String[] args) {
    SpringApplication.run(CarteiraApplication.class, args);
  }
}
