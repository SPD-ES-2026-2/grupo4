package br.ufg.inf.ordemsync.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuracoes globais de CORS e especificacao OpenAPI 3 da API OrdemSync.
 */
@Configuration
public class ConfiguracaoApi implements WebMvcConfigurer {

    /**
     * Construtor padrao utilizado pelo container Spring.
     */
    public ConfiguracaoApi() {
    }

    /**
     * Libera requisicoes cross-origin oriundas do portal web Next.js em {@code http://localhost:3000}.
     *
     * @param registry registro de mapeamentos CORS do Spring MVC
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:3000")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    /**
     * Define os metadados da documentacao OpenAPI 3 exposta pelo Springdoc.
     *
     * @return configuracao {@link OpenAPI} da API OrdemSync
     */
    @Bean
    public OpenAPI especificacaoOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("OrdemSync API")
                        .version("1.0.0")
                        .description("API REST para gestao e sincronizacao de ordens de servico "
                                + "com suporte a negociacao de conteudo JSON e XML."));
    }
}
