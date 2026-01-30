package bootcamp.micro.transaction_service.client.dto;

import java.math.BigDecimal;

public record AccountExternalResponse(
        String id,
        String accountNumber,
        BigDecimal balance,
        String type,
        String customerId,
        // --- Nuevos campos para la lógica de comisiones ---
        Integer maxFreeTransactions,    // Límite permitido
        Integer transactionCount,       // Transacciones ya realizadas
        BigDecimal transactionFeeAmount // Cuánto cobrar por exceso
) {}
