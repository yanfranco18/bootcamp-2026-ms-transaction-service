package bootcamp.micro.transaction_service.client;

import bootcamp.micro.transaction_service.client.dto.AccountExternalResponse;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface AccountClient {
    Mono<AccountExternalResponse> getAccountById(String id);
    Mono<Void> updateBalance(String id, BigDecimal newBalance);
    // Nuevo método para actualizar saldo y contador simultáneamente
    //•	Todas las cuentas bancarias tendrán un número máximo de transacciones (depósitos y retiros)
    // que no cobrará comisión y superado ese número se cobrará comisión por cada transacción realizada.
    Mono<Void> updateAccountState(String id, BigDecimal newBalance, Integer transactionCount);
    // Nuevo método para localizar la cuenta destino/origen por su número visible
    Mono<AccountExternalResponse> findByAccountNumber(String accountNumber);
}
