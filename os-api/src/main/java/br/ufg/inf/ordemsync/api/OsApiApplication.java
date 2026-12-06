package br.ufg.inf.ordemsync.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Classe principal da API REST OrdemSync em Spring Boot 4.2.
 */
@SpringBootApplication
public class OsApiApplication {

    /**
     * Construtor padrao da aplicacao Spring Boot.
     */
    public OsApiApplication() {
    }

    /**
     * Inicia o servidor embutido da API OrdemSync.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        SpringApplication.run(OsApiApplication.class, args);
    }
}
