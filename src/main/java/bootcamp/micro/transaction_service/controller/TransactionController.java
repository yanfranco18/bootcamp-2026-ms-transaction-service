package bootcamp.micro.transaction_service.controller;

import bootcamp.micro.transaction_service.controller.dto.*;
import bootcamp.micro.transaction_service.service.TransactionService;
import bootcamp.micro.transaction_service.service.dto.BalanceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import java.time.LocalDate;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transaction Controller", description = "Orquestador de operaciones financieras: depósitos, retiros, consumos y pagos")
public class TransactionController {

    private final TransactionService service;

    @Operation(
            summary = "Procesar transacción de cuenta bancaria",
            description = "Registra un depósito (DEPOSIT) o retiro (WITHDRAWAL). Actualiza el saldo en Account-Service."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Transacción de cuenta procesada exitosamente"),
            @ApiResponse(responseCode = "400", description = "Saldo insuficiente o tipo de transacción inválido")
    })
    @PostMapping("/account")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<TransactionResponse> createAccountTransaction(@Valid @RequestBody TransactionRequest request) {
        log.info("Recibida solicitud de transacción: {} por {} para el producto {}",
                request.type(), request.amount(), request.productId());
        return service.createAccountTransaction(request);
    }

    @Operation(
            summary = "Consultar historial por producto",
            description = "Retorna todos los movimientos (Flux) asociados a una cuenta o tarjeta específica."
    )
    @GetMapping("/product/{productId}")
    public Flux<TransactionResponse> getHistoryByProduct(
            @Parameter(description = "ID del producto (cuenta/crédito)", example = "696f7fc156ddad8029520b8a")
            @PathVariable String productId) {
        log.info("Petición GET recibida para historial del producto: {}", productId);
        return service.findByProductId(productId);
    }

    @Operation(
            summary = "Procesar pago de crédito",
            description = "Registra un abono (PAYMENT) a la deuda de un crédito o tarjeta. Actualiza saldo en Credit-Service."
    )
    @PostMapping("/credit")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<TransactionResponse> createCreditTransaction(@Valid @RequestBody TransactionRequest request) {
        log.info("Recibida solicitud de transacción de CRÉDITO: Tipo={}, Monto={}, Producto={}",
                request.type(), request.amount(), request.productId());
        return service.createCreditTransaction(request);
    }

    @Operation(
            summary = "Procesar consumo de tarjeta",
            description = "Registra un gasto (CONSUMPTION). Valida que no exceda el límite de crédito otorgado."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Consumo autorizado"),
            @ApiResponse(responseCode = "400", description = "Límite de crédito excedido")
    })
    @PostMapping("/credit/consumption")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<TransactionResponse> createCreditConsumption(@Valid @RequestBody TransactionRequest request) {
        log.info("Solicitud de CONSUMO recibida para el producto: {}", request.productId());
        return service.createCreditConsumption(request);
    }

    @Operation(
            summary = "Consultar saldo consolidado",
            description = "Obtiene el balance contable y el monto disponible para gastar en tiempo real."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Consulta de saldo exitosa"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado en los microservicios core")
    })
    @GetMapping("/balance/{productType}/{productId}")
    @ResponseStatus(HttpStatus.OK)
    public Mono<BalanceResponse> getBalance(
            @Parameter(description = "Tipo de producto", schema = @Schema(allowableValues = {"ACCOUNT", "CREDIT"}))
            @PathVariable String productType,
            @PathVariable String productId) {

        log.info("Solicitud de saldo recibida para el tipo: {} e ID: {}", productType, productId);
        return service.getBalance(productType, productId);
    }

    @Operation(
            summary = "Realizar transferencia entre cuentas",
            description = "Transfiere fondos desde una cuenta de origen a una de destino (mismo banco). " +
                    "No aplica comisiones y actualiza ambos saldos de forma coordinada."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Transferencia completada exitosamente"),
            @ApiResponse(responseCode = "400", description = "Saldo insuficiente en la cuenta de origen"),
            @ApiResponse(responseCode = "404", description = "Una o ambas cuentas no existen")
    })
    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<TransactionResponse> transfer(@Valid @RequestBody TransferRequest request) {
        log.info("Recibida solicitud de TRANSFERENCIA: De={} Para={} Monto={}",
                request.sourceAccountNumber(), request.targetAccountNumber(), request.amount());
        return service.transfer(request);
    }

    @Operation(
            summary = "Generar reporte de movimientos por intervalo (Fechas)",
            description = "Obtiene el historial detallado de transacciones de un producto filtrando por rango de fechas (YYYY-MM-DD)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Reporte generado exitosamente"),
            @ApiResponse(responseCode = "400", description = "Formato de fecha inválido o rango coherente fallido")
    })
    @GetMapping("/report/{productId}")
    @ResponseStatus(HttpStatus.OK)
    public Mono<ProductReportResponse> getReport(
            @Parameter(description = "ID del producto", example = "696f7fc156ddad8029520b8a")
            @PathVariable String productId,
            @Parameter(description = "Fecha inicial (formato YYYY-MM-DD)", example = "2024-01-01")
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate startDate,
            @Parameter(description = "Fecha final (formato YYYY-MM-DD)", example = "2024-01-31")
            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate endDate) {

        log.info("Solicitud de reporte recibida para el producto: {} desde {} hasta {}",
                productId, startDate, endDate);

        return service.generateReport(productId, startDate, endDate);
    }

    @Operation(
            summary = "Consultar últimos 10 movimientos",
            description = "Retorna un flujo (Flux) con las últimas 10 transacciones de una tarjeta (vía su cuenta o crédito) ordenadas por fecha descendente."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de movimientos obtenida exitosamente"),
            @ApiResponse(responseCode = "400", description = "ID de producto inválido")
    })
    @GetMapping("/last-movements/{productId}")
    @ResponseStatus(HttpStatus.OK)
    public Mono<LastMovementsResponse> getLast10Movements(
            @Parameter(description = "ID del producto (cuenta vinculada a débito o ID de crédito)", example = "696f7fc156ddad8029520b8a")
            @PathVariable String productId) {

        log.info("Petición recibida para los últimos 10 movimientos del producto: {}", productId);

        return service.getLast10Movements(productId);
    }
}