package bootcamp.micro.transaction_service.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * Record para capturar la solicitud de una transacción.
 * Valida que los campos esenciales no sean nulos y el monto sea positivo.
 */
public record TransactionRequest(
        @NotBlank(message = "El ID del producto es obligatorio")
        String productId,
        @NotBlank(message = "El tipo de producto (ACCOUNT o CREDIT) es obligatorio")
        String productType,
        @NotBlank(message = "El tipo de transacción (DEPOSIT, WITHDRAWAL, PAYMENT) es obligatorio")
        String type,
        @NotNull(message = "El monto es obligatorio")
        @Positive(message = "El monto debe ser mayor a cero")
        BigDecimal amount,
        String description
) {}
