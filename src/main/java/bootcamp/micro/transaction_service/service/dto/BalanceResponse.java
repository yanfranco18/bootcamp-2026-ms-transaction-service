package bootcamp.micro.transaction_service.service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BalanceResponse(
        String productId,
        String productType, // ACCOUNT o CREDIT
        BigDecimal currentBalance, // Saldo contable
        BigDecimal availableAmount, // Lo que puede gastar hoy
        LocalDateTime lastUpdate
) {}