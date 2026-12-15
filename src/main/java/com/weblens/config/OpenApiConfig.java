package com.weblens.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger configuration for WebLens REST API documentation.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI webLensOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("WebLens REST API")
                        .version("1.0.0")
                        .description("Intelligent Website Quality Analysis Platform API: "
                                + "analyze performance, accessibility, usability, and security.")
                        .contact(new Contact().name("WebLens")));
    }
}
