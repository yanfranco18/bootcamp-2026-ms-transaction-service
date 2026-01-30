package bootcamp.micro.transaction_service.controller.dto;

import java.util.List;

public record LastMovementsResponse(
        String productId,
        List<TransactionResponse> lastMovements
) {}
