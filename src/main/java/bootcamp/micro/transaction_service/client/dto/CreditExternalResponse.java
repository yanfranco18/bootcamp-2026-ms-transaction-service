package bootcamp.micro.transaction_service.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record CreditExternalResponse(
        String id,
        String customerId,
        String type,          // Ej: PERSONAL, BUSINESS, CREDIT_CARD
        @JsonProperty("limitAmount")
        BigDecimal limit,     // Límite total (solo para tarjetas de crédito)
        BigDecimal balanceDue // Deuda actual acumulada
) {}
