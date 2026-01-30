package bootcamp.micro.transaction_service.service.dto;

import bootcamp.micro.transaction_service.controller.dto.TransactionRequest;

import java.math.BigDecimal;

/**
 * Clase de soporte interna para mantener el estado
 * durante el flujo reactivo de una transacción.
 */
public record TransactionInternalContext(
        String accountId,
        BigDecimal newBalance,
        TransactionRequest request,
        Integer nextTransactionCount,
        BigDecimal feeApplied // <--- Agregamos esto para no perder el dato del cobro
) {}
