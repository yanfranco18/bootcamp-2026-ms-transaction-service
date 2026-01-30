package bootcamp.micro.transaction_service.controller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Record para devolver la información de la transacción procesada.
 */
public record TransactionResponse(
        String id,
        String productId,
        String targetAccountNumber, // Nuevo: Para ver a quién se transfirió
        String type,
        BigDecimal amount,
        BigDecimal fee,          // <--- Nuevo: Comisión cobrada
        BigDecimal balanceAfter, // <--- Nuevo: Saldo resultante
        String description,
        LocalDateTime transactionDate
) {}
