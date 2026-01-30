package bootcamp.micro.transaction_service.mapper;

import bootcamp.micro.transaction_service.controller.dto.TransactionRequest;
import bootcamp.micro.transaction_service.controller.dto.TransactionResponse;
import bootcamp.micro.transaction_service.controller.dto.TransferRequest;
import bootcamp.micro.transaction_service.repository.entity.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.math.BigDecimal;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface TransactionMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "transactionDate", ignore = true)
    @Mapping(target = "fee", ignore = true)          // Se asigna en el Service
    @Mapping(target = "balanceAfter", ignore = true) // Se asigna en el Service
    Transaction toEntity(TransactionRequest request);

    // Mapeo automático de fee y balanceAfter hacia el Response
    TransactionResponse toResponse(Transaction entity);

    // NUEVO: Mapeo para transferencias usando múltiples fuentes
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "transactionDate", ignore = true)
    @Mapping(target = "productType", constant = "ACCOUNT")
    @Mapping(target = "type", constant = "TRANSFER_OUT")
    @Mapping(target = "fee", constant = "0") // Por requerimiento: 0 comisión
    @Mapping(target = "productId", source = "sourceId")
    @Mapping(target = "targetProductId", source = "targetId")
    @Mapping(target = "targetAccountNumber", source = "request.targetAccountNumber")
    @Mapping(target = "amount", source = "request.amount")
    @Mapping(target = "description", source = "request.description")
    @Mapping(target = "balanceAfter", source = "newBalance")
    Transaction toTransferEntity(TransferRequest request, String sourceId, String targetId, BigDecimal newBalance);
}