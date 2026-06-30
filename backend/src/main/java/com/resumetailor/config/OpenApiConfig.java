package com.resumetailor.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI Resume Tailor API")
                        .description("Multi-Agent AI Resume Optimization Platform")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Resume Tailor Team")
                                .email("support@resumetailor.ai"))
                        .license(new License().name("MIT")));
    }
}
