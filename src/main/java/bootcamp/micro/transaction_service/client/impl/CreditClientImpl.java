package bootcamp.micro.transaction_service.client.impl;

import bootcamp.micro.transaction_service.client.CreditClient;
import bootcamp.micro.transaction_service.client.dto.CreditExternalResponse;
import bootcamp.micro.transaction_service.exception.TransactionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Service
@Slf4j
@RequiredArgsConstructor
public class CreditClientImpl implements CreditClient {
    private final WebClient creditWebClient;

    @Override
    public Mono<CreditExternalResponse> getCreditById(String id) {
        return creditWebClient.get()
                .uri("/{id}", id)
                .retrieve()
                // Manejo de error si el crédito no existe en el otro micro
                .onStatus(status -> status.equals(HttpStatus.NOT_FOUND),
                        response -> Mono.error(new TransactionException("El crédito no existe en el sistema", HttpStatus.NOT_FOUND)))
                .bodyToMono(CreditExternalResponse.class)
                .doOnNext(c -> log.info("Datos recibidos: Límite={}, Deuda={}", c.limit(), c.balanceDue()))
                .doOnError(e -> log.error("Error al consultar Credit-Service: {}", e.getMessage()));
    }

    @Override
    public Mono<Void> updateBalance(String id, BigDecimal newBalanceDue) {
        return creditWebClient.patch()
                .uri("/{id}/balance?amount={amount}", id, newBalanceDue)
                .retrieve()
                .bodyToMono(Void.class);
    }
}
