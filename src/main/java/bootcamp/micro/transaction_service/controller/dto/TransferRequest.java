package bootcamp.micro.transaction_service.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "La cuenta de origen es obligatoria")
        String sourceAccountNumber,

        @NotBlank(message = "La cuenta de destino es obligatoria")
        String targetAccountNumber,

        @NotNull(message = "El monto no puede ser nulo")
        @Positive(message = "El monto debe ser mayor a cero")
        BigDecimal amount,

        String description
) {}
