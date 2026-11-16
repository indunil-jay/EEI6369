package eei6369.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("EEI6369 Todo & Auth REST API")
                        .version("1.0.0")
                        .description("REST API documentation for EEI6369 Todo management and User Authentication services.")
                        .contact(new Contact().name("EEI6369 Team")));
    }
}
