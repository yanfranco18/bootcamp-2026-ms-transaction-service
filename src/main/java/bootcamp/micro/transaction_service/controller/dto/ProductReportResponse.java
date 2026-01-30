package bootcamp.micro.transaction_service.controller.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ProductReportResponse(
        String productId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        List<TransactionResponse> movements
) {}
