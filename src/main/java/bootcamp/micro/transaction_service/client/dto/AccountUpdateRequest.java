package bootcamp.micro.transaction_service.client.dto;

import java.math.BigDecimal;

public record AccountUpdateRequest(
        BigDecimal balance,
        Integer transactionCount
) {}
