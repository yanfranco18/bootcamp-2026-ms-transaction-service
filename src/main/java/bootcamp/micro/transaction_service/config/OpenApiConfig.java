package bootcamp.micro.transaction_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI transactionServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Transaction Service API")
                        .description("Microservicio encargado de procesar consumos, pagos y consultas de saldo de productos financieros.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipo de Arquitectura")
                                .email("soporte@banco.com")));
    }
}
