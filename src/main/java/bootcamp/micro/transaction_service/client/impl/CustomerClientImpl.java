package bootcamp.micro.transaction_service.client.impl;

import bootcamp.micro.transaction_service.client.CustomerClient;
import bootcamp.micro.transaction_service.client.dto.CustomerExternalResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class CustomerClientImpl implements CustomerClient {
    private final WebClient customerWebClient;

    @Override
    public Mono<CustomerExternalResponse> getCustomerById(String id) {
        return customerWebClient.get().uri("/{id}", id)
                .retrieve()
                .bodyToMono(CustomerExternalResponse.class);
    }
}