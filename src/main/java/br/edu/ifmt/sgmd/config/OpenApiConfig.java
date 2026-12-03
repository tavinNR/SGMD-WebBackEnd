package br.edu.ifmt.sgmd.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI sgmdOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("SGMD API")
                .description("API do Sistema de Gestão de Materiais Didáticos. A autenticação utiliza sessão HTTP (cookie JSESSIONID).")
                .version("1.0.0"));
    }
}
