package bootcamp.micro.transaction_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient customerWebClient(WebClient.Builder builder, @Value("${application.services.customer-url}") String url) {
        return builder.baseUrl(url).build();
    }

    @Bean
    public WebClient accountWebClient(WebClient.Builder builder, @Value("${application.services.account-url}") String url) {
        return builder.baseUrl(url).build();
    }

    @Bean
    public WebClient creditWebClient(WebClient.Builder builder, @Value("${application.services.credit-url}") String url) {
        return builder.baseUrl(url).build();
    }
}
