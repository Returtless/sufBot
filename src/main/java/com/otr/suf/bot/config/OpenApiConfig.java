package com.otr.suf.bot.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Конфигурация OpenAPI/Swagger для документации API.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SUF Bot Backend API")
                        .version("0.0.1-SNAPSHOT")
                        .description("""
                                REST API для чат-бота системы управления финансами (СУФ).
                                
                                **Основные возможности:**
                                - Чат с пользователями через LLM (Gemma3-12B через Ollama)
                                - Управление базой знаний (документы, чанки)
                                - Гибридный поиск по базе знаний (векторный + полнотекстовый)
                                - Переранжировка результатов через LLM
                                
                                **Аутентификация:**
                                Используется HTTP Basic Authentication. По умолчанию:
                                - Username: `admin`
                                - Password: `admin`
                                """)
                        .contact(new Contact()
                                .name("SUF Bot Team")
                                .email("support@example.com"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://example.com/license")))
                .addSecurityItem(new SecurityRequirement().addList("basicAuth"))
                .components(new Components()
                        .addSecuritySchemes("basicAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")
                                .description("HTTP Basic Authentication")));
    }
}

