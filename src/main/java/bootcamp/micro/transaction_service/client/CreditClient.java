package bootcamp.micro.transaction_service.client;

import bootcamp.micro.transaction_service.client.dto.CreditExternalResponse;
import bootcamp.micro.transaction_service.controller.dto.TransactionRequest;
import bootcamp.micro.transaction_service.controller.dto.TransactionResponse;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface CreditClient {
    Mono<CreditExternalResponse> getCreditById(String id);
    Mono<Void> updateBalance(String id, BigDecimal newBalanceDue);
}