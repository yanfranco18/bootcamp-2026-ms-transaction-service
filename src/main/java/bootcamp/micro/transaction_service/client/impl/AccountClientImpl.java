package bootcamp.micro.transaction_service.client.impl;

import bootcamp.micro.transaction_service.client.AccountClient;
import bootcamp.micro.transaction_service.client.dto.AccountExternalResponse;
import bootcamp.micro.transaction_service.exception.TransactionException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class AccountClientImpl implements AccountClient {
    private final WebClient accountWebClient;

    @Override
    public Mono<AccountExternalResponse> getAccountById(String id) {
        return accountWebClient.get().uri("/{id}", id)
                .retrieve()
                .bodyToMono(AccountExternalResponse.class);
    }

    @Override
    public Mono<Void> updateBalance(String id, BigDecimal newBalance) {
        return accountWebClient.patch()
                .uri("/{id}/balance?amount={amount}", id, newBalance)
                .retrieve()
                .bodyToMono(Void.class);
    }

    @Override
    public Mono<Void> updateAccountState(String id, BigDecimal newBalance, Integer transactionCount) {
        return accountWebClient.patch()
                .uri(uriBuilder -> uriBuilder
                        .path("/{id}/state")
                        .queryParam("balance", newBalance)
                        .queryParam("count", transactionCount)
                        .build(id))
                .retrieve()
                .bodyToMono(Void.class);
    }

    @Override
    public Mono<AccountExternalResponse> findByAccountNumber(String accountNumber) {
        return accountWebClient.get()
                .uri("/number/{accountNumber}", accountNumber)
                .retrieve()
                // Si el Account-Service responde 404, lanzamos nuestra excepción personalizada
                .onStatus(status -> status.value() == 404, response ->
                        Mono.error(new TransactionException(
                                "La cuenta destino no existe",
                                HttpStatus.NOT_FOUND))
                )
                .bodyToMono(AccountExternalResponse.class);
    }
}