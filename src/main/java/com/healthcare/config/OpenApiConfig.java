package com.healthcare.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI appointmentSchedulingOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Appointment Scheduling System API")
                        .version("1.0.0")
                        .description("Healthcare appointment scheduling: doctors, patients, slots, "
                                + "bookings, medical records and statistics. Authenticate via /api/auth/login "
                                + "and authorize requests with the Bearer access token.")
                        .contact(new Contact().name("Healthcare Platform").email("support@healthcare.local"))
                        .license(new License().name("MIT")))
                .schemaRequirement(SECURITY_SCHEME, new SecurityScheme()
                        .name(SECURITY_SCHEME)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT"));
    }
}
