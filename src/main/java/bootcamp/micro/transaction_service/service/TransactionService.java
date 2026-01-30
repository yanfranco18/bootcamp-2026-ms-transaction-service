package bootcamp.micro.transaction_service.service;

import bootcamp.micro.transaction_service.controller.dto.*;
import bootcamp.micro.transaction_service.service.dto.BalanceResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

public interface TransactionService {
    Mono<TransactionResponse> createAccountTransaction(TransactionRequest request);
    //El sistema debe permitir consultar todos los movimientos de un producto bancario que tiene un cliente.
    Flux<TransactionResponse> findByProductId(String productId);
    /**
     * Procesa pagos y consumos asociados a productos de crédito.
     * @param request Datos de la transacción de crédito.
     * @return Mono con la transacción procesada y guardada.
     */
    Mono<TransactionResponse> createCreditTransaction(TransactionRequest request);
    //Un cliente puede cargar consumos a sus tarjetas de crédito en base a su límite de crédito.
    Mono<TransactionResponse> createCreditConsumption(TransactionRequest request);
    //El sistema debe permitir consultar los saldos disponibles en sus productos como: cuentas bancarias y tarjetas de crédito.
    Mono<BalanceResponse> getBalance(String productType, String productId);
    //Implementar las transferencias bancarias entre cuentas del mismo cliente y cuentas a terceros del mismo banco.
    Mono<TransactionResponse> transfer(TransferRequest request);
    //Generar un reporte completo y general por producto del banco en intervalo de tiempo especificado por el usuario.
    Mono<ProductReportResponse> generateReport(String productId, LocalDate start, LocalDate end);
    /**
     * Obtiene los últimos 10 movimientos registrados para un producto específico.
     * * @param productId ID de la cuenta (para débito) o del crédito (para crédito).
     * @return Flux con las últimas 10 transacciones ordenadas por fecha descendente.
     */
    Mono<LastMovementsResponse> getLast10Movements(String productId);
}
