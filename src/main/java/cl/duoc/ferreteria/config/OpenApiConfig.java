package cl.duoc.ferreteria.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentación Swagger (OpenAPI): http://localhost:8080/swagger-ui.html */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Ferretería Los Maestros")
                        .version("v1")
                        .description("API REST de la tienda: catálogo, usuarios, compras (boletas) y panel de administración. "
                                + "Para probar las rutas protegidas: haz login en POST /api/v1/auth/login, copia el token "
                                + "y pulsa el botón Authorize.")
                        .contact(new Contact().name("Equipo DSY1104 - Duoc UC")))
                .components(new Components().addSecuritySchemes(ESQUEMA,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA));
    }
}
