package bootcamp.micro.transaction_service.service.impl;

import bootcamp.micro.transaction_service.client.AccountClient;
import bootcamp.micro.transaction_service.client.CreditClient;
import bootcamp.micro.transaction_service.client.dto.AccountExternalResponse;
import bootcamp.micro.transaction_service.client.dto.CreditExternalResponse;
import bootcamp.micro.transaction_service.controller.dto.*;
import bootcamp.micro.transaction_service.exception.TransactionException;
import bootcamp.micro.transaction_service.mapper.TransactionMapper;
import bootcamp.micro.transaction_service.repository.TransactionRepository;
import bootcamp.micro.transaction_service.repository.entity.Transaction;
import bootcamp.micro.transaction_service.service.TransactionService;
import bootcamp.micro.transaction_service.service.dto.BalanceResponse;
import bootcamp.micro.transaction_service.service.dto.TransactionInternalContext;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.util.function.Tuple2;

import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository repository;
    private final TransactionMapper mapper;
    private final AccountClient accountClient;
    private final CreditClient creditClient;

    @Override
    public Mono<TransactionResponse> createAccountTransaction(TransactionRequest request) {
        log.info("Iniciando flujo de transacción para producto: {}", request.productId());

        return accountClient.getAccountById(request.productId())
                .flatMap(account -> processTransactionBySide(account, request))
                .flatMap(this::saveAndSyncBalance);
    }

    /**
     * Obtiene el historial de transacciones de un producto específico.
     * @param productId ID del producto (cuenta o crédito).
     * @return Flux de TransactionResponse ordenados por fecha.
     */
    @Override
    public Flux<TransactionResponse> findByProductId(String productId) {
        log.info("Consultando historial de transacciones para el producto: {}", productId);
        return repository.findByProductId(productId)
                .map(mapper::toResponse)
                .doOnComplete(() -> log.info("Consulta de historial finalizada para: {}", productId));
    }

    /**
     * Orquesta la lógica de negocio según el tipo de operación solicitada.
     * Utiliza Pattern Matching para derivar la ejecución a métodos especializados.
     * * @param account Datos actuales de la cuenta obtenidos del microservicio externo.
     * @param request Datos de la solicitud de transacción.
     * @return Un Mono con el contexto interno que contiene el nuevo saldo calculado.
     */
    private Mono<TransactionInternalContext> processTransactionBySide(AccountExternalResponse account, TransactionRequest request) {
        return switch (request.type().toUpperCase()) {
            case "DEPOSIT" -> executeDeposit(account, request);
            case "WITHDRAWAL" -> executeWithdrawal(account, request);
            default -> {
                log.warn("Tipo de operación no soportada: {}", request.type());
                yield Mono.error(new TransactionException("Tipo de operación no válida", HttpStatus.BAD_REQUEST));
            }
        };
    }

    /**
     * Realiza el cálculo matemático para un depósito.
     * Incrementa el saldo actual con el monto de la transacción.
     * * @param account Cuenta destino del depósito.
     * @param request Solicitud con el monto a depositar.
     * @return Contexto con el saldo incrementado.
     */
    private Mono<TransactionInternalContext> executeDeposit(AccountExternalResponse account, TransactionRequest request) {
        // 1. Determinar si aplica comisión
        boolean appliesFee = account.transactionCount() >= account.maxFreeTransactions();
        BigDecimal fee = appliesFee ? account.transactionFeeAmount() : BigDecimal.ZERO;

        // 2. Cálculo: Nuevo Saldo = Saldo Actual + Monto - Comisión
        BigDecimal newBalance = account.balance().add(request.amount()).subtract(fee);

        log.info("Depósito - Cuenta: {} | Comisión aplicada: {} | Nuevo Saldo: {}", account.id(), fee, newBalance);

        return Mono.just(new TransactionInternalContext(
                account.id(),
                newBalance,
                request,
                account.transactionCount() + 1, // Incrementamos el contador
                fee
        ));
    }

    /**
     * Valida y calcula el saldo para un retiro.
     * Verifica que la cuenta posea fondos suficientes antes de proceder.
     * * @param account Cuenta de origen del retiro.
     * @param request Solicitud con el monto a retirar.
     * @return Contexto con el saldo disminuido si la validación es exitosa.
     * @throws TransactionException Si el saldo es menor al monto solicitado.
     */
    private Mono<TransactionInternalContext> executeWithdrawal(AccountExternalResponse account, TransactionRequest request) {
        // 1. Determinar si aplica comisión
        boolean appliesFee = account.transactionCount() >= account.maxFreeTransactions();
        BigDecimal fee = appliesFee ? account.transactionFeeAmount() : BigDecimal.ZERO;

        // 2. El total a descontar es el Monto solicitado + la Comisión
        BigDecimal totalDeduction = request.amount().add(fee);

        // 3. Validar si tiene saldo para el monto Y para la comisión
        if (account.balance().compareTo(totalDeduction) < 0) {
            log.error("Saldo insuficiente: requerido {} (monto+comisión), disponible {}", totalDeduction, account.balance());
            return Mono.error(new TransactionException("Saldo insuficiente para la operación y comisión", HttpStatus.BAD_REQUEST));
        }

        BigDecimal newBalance = account.balance().subtract(totalDeduction);

        return Mono.just(new TransactionInternalContext(
                account.id(),
                newBalance,
                request,
                account.transactionCount() + 1,
                fee
        ));
    }

    /**
     * Realiza la persistencia de la transacción y sincroniza el estado con el
     * microservicio de cuentas de manera atómica dentro del flujo reactivo.
     * * @param ctx Contexto interno con los datos procesados y listos para persistir.
     * @return La respuesta de la transacción ya mapeada al DTO de salida.
     */
    private Mono<TransactionResponse> saveAndSyncBalance(TransactionInternalContext ctx) {
        // 1. Mapeamos el request base a la entidad
        Transaction entity = mapper.toEntity(ctx.request());

        // 2. Seteamos metadatos de la operación
        entity.setTransactionDate(LocalDateTime.now());

        // 3. Guardamos el saldo que quedó DESPUÉS de la operación (Auditoría)
        entity.setBalanceAfter(ctx.newBalance());

        // 4. Calculamos y guardamos la comisión aplicada en esta transacción específica
        // La comisión es la diferencia entre el saldo proyectado sin comisión y el nuevo balance.
        // O más simple: lo calculamos restando el monto al movimiento.
        BigDecimal feeApplied = calculateFeeFromContext(ctx);
        entity.setFee(feeApplied);

        log.info("Persistiendo transacción con comisión: {} y saldo resultante: {}", feeApplied, ctx.newBalance());

        return repository.save(entity)
                .flatMap(savedTx ->
                        // 5. Sincronización atómica con Account-Service
                        accountClient.updateAccountState(
                                        ctx.accountId(),
                                        ctx.newBalance(),
                                        ctx.nextTransactionCount()
                                )
                                .doOnSuccess(v -> log.info("Sincronización exitosa con Account-Service para cuenta: {}", ctx.accountId()))
                                .thenReturn(mapper.toResponse(savedTx))
                );
    }

    /**
     * Método auxiliar para determinar qué comisión se guardará en el ticket de transacción.
     */
    private BigDecimal calculateFeeFromContext(TransactionInternalContext ctx) {
        // Aquí puedes recuperar el fee si lo añades al record TransactionInternalContext
        // O calcularlo restando (SaldoAnterior +/- Monto) - SaldoNuevo.
        // Por simplicidad, si no quieres recalcular, lo ideal es que el Record lo traiga.
        return ctx.feeApplied() != null ? ctx.feeApplied() : BigDecimal.ZERO;
    }

    /**
     * Implementación de la lógica para transacciones de crédito.
     * Aplica el principio de orquestación reactiva para validar, calcular y persistir.
     */
    @Override
    public Mono<TransactionResponse> createCreditTransaction(TransactionRequest request) {
        log.info("Iniciando procesamiento de crédito: tipo {} para producto {}", request.type(), request.productId());

        return creditClient.getCreditById(request.productId())
                .switchIfEmpty(Mono.error(new TransactionException("El crédito no existe", HttpStatus.NOT_FOUND)))
                .flatMap(credit -> validateAndCalculateDebt(credit, request))
                .flatMap(this::saveAndSyncCredit);
    }

    /**
     * Orquesta la validación y el cálculo de la nueva deuda según el tipo de operación.
     * @param credit Datos actuales del crédito obtenidos del microservicio externo.
     * @param request Solicitud de la transacción.
     * @return Mono con el contexto interno listo para persistir.
     */
    private Mono<TransactionInternalContext> validateAndCalculateDebt(CreditExternalResponse credit, TransactionRequest request) {
        return switch (request.type().toUpperCase()) {
            case "PAYMENT" -> calculatePayment(credit, request);
            case "CONSUMPTION" -> calculateConsumption(credit, request);
            default -> Mono.error(new TransactionException("Tipo de operación de crédito no válida", HttpStatus.BAD_REQUEST));
        };
    }

    /**
     * Realiza la lógica de Pago de Crédito.
     * Un pago disminuye el saldo deudor (balanceDue).
     * * @param credit Estado actual del crédito.
     * @param request Datos del pago.
     * @return Contexto con el nuevo saldo deudor reducido.
     */
    private Mono<TransactionInternalContext> calculatePayment(CreditExternalResponse credit, TransactionRequest request) {
        log.debug("Calculando pago para crédito {}. Deuda actual: {}", credit.id(), credit.balanceDue());

        // Nueva Deuda = Deuda Actual - Monto Pagado
        BigDecimal newBalanceDue = credit.balanceDue().subtract(request.amount());

        // Regla de Negocio: No se puede pagar más de lo que se debe (evitar saldos a favor en créditos simples)
        if (newBalanceDue.compareTo(BigDecimal.ZERO) < 0) {
            return Mono.error(new TransactionException("El monto del pago excede la deuda actual del crédito", HttpStatus.BAD_REQUEST));
        }

        return Mono.just(new TransactionInternalContext(credit.id(), newBalanceDue, request, null, null));
    }

    /**
     * Realiza la lógica de Consumo (Tarjeta/Préstamo).
     * Un consumo aumenta el saldo deudor (balanceDue).
     * * @param credit Estado actual del crédito.
     * @param request Datos del consumo.
     * @return Contexto con el nuevo saldo deudor incrementado.
     */
    private Mono<TransactionInternalContext> calculateConsumption(CreditExternalResponse credit, TransactionRequest request) {
        log.debug("Calculando consumo para crédito {}. Límite: {}", credit.id(), credit.limit());

        BigDecimal newBalanceDue = credit.balanceDue().add(request.amount());

        // Regla de Negocio: El nuevo saldo deudor no debe exceder el límite de crédito otorgado
        if (credit.limit() != null && newBalanceDue.compareTo(credit.limit()) > 0) {
            return Mono.error(new TransactionException("Límite de crédito insuficiente para realizar este consumo", HttpStatus.BAD_REQUEST));
        }

        return Mono.just(new TransactionInternalContext(credit.id(), newBalanceDue, request, null, null));
    }

    @Override
    public Mono<TransactionResponse> createCreditConsumption(TransactionRequest request) {
        return creditClient.getCreditById(request.productId()) // Paso 1: Obtener datos
                .flatMap(credit -> validateCreditLimit(credit, request)) // Paso 2: Validar
                .flatMap(this::saveAndSyncCredit); // Paso 3 y 4: Persistir y mapear a Response
    }

    /**
     * Paso 2: Lógica de validación del límite (Cupo Disponible).
     * Compara la deuda actual más el nuevo consumo contra el límite permitido.
     * * @param credit Información obtenida del microservicio externo (Paso 1).
     * @param request Solicitud del consumo.
     * @return Mono con el contexto interno si la validación es exitosa.
     */
    private Mono<TransactionInternalContext> validateCreditLimit(CreditExternalResponse credit, TransactionRequest request) {
        log.info("Validando cupo disponible para el crédito: {}", credit.id());

        // 1. Calculamos cuál sería la deuda total después de este consumo
        BigDecimal newBalanceDue = credit.balanceDue().add(request.amount());

        // 2. Verificamos que el producto tenga un límite definido
        if (credit.limit() == null) {
            log.error("El crédito {} no tiene un límite (limitAmount) configurado.", credit.id());
            return Mono.error(new TransactionException(
                    "Error de configuración: El producto no tiene límite de crédito definido.",
                    HttpStatus.INTERNAL_SERVER_ERROR));
        }

        // 3. LA REGLA DE ORO: ¿La nueva deuda supera el límite?
        if (newBalanceDue.compareTo(credit.limit()) > 0) {
            // Calculamos el disponible real para darle un mensaje útil al cliente
            BigDecimal disponible = credit.limit().subtract(credit.balanceDue());

            log.warn("Consumo denegado. Deuda proyectada: {} | Límite: {} | Disponible: {}",
                    newBalanceDue, credit.limit(), disponible);

            return Mono.error(new TransactionException(
                    String.format("Límite de crédito insuficiente. Cupo disponible: %s", disponible),
                    HttpStatus.BAD_REQUEST));
        }

        // Si pasa la validación, creamos el contexto interno para el siguiente paso
        log.info("Validación exitosa. Cupo suficiente para el consumo de: {}", request.amount());

        // Usamos tu record TransactionInternalContext (accountId es el ID del crédito aquí)
        return Mono.just(new TransactionInternalContext(
                credit.id(),
                newBalanceDue,
                request,
                null,
                null
        ));
    }

    /**
     * Finaliza la transacción guardándola en la base de datos local y
     * notificando al microservicio de créditos para actualizar su estado.
     * * @param ctx Contexto con los datos validados y calculados.
     * @return Mono con la respuesta formateada para el cliente.
     */
    private Mono<TransactionResponse> saveAndSyncCredit(TransactionInternalContext ctx) {
        Transaction entity = mapper.toEntity(ctx.request());
        entity.setTransactionDate(LocalDateTime.now());

        return repository.save(entity)
                .flatMap(savedTx -> creditClient.updateBalance(ctx.accountId(), ctx.newBalance())
                        .doOnSuccess(v -> log.info("Sincronización exitosa con Credit Service para el producto: {}", ctx.accountId()))
                        .thenReturn(mapper.toResponse(savedTx)));
    }

    /**
     * Procesa la consulta de saldos consolidados para diferentes tipos de productos financieros.
     * <p>
     * Este método actúa como un orquestador que decide qué microservicio externo consultar
     * basándose en el tipo de producto proporcionado. Centraliza la lógica de cálculo
     * de "saldo disponible" para abstraer la complejidad al consumidor final.
     * </p>
     *
     * @param productType Tipo de producto a consultar (Ej: "ACCOUNT" para cuentas, "CREDIT" para tarjetas).
     * @param productId   Identificador único del producto en el microservicio correspondiente.
     * @return Un {@link Mono} que emite la respuesta {@link BalanceResponse} con el saldo calculado.
     * @throws TransactionException Si el tipo de producto no es soportado o no se encuentra el producto.
     */
    @Override
    public Mono<BalanceResponse> getBalance(String productType, String productId) {
        log.info("Iniciando consulta de saldo - Tipo: {}, ID: {}", productType, productId);

        return switch (productType.toUpperCase()) {
            case "ACCOUNT" -> processAccountBalance(productId);
            case "CREDIT" -> processCreditBalance(productId);
            default -> Mono.error(new TransactionException(
                    "Tipo de producto no soportado: " + productType, HttpStatus.BAD_REQUEST));
        };
    }

    /**
     * Obtiene y procesa el saldo de una cuenta bancaria desde el Account-Service.
     * <p>
     * Para cuentas bancarias, el saldo disponible es equivalente al balance actual (currentBalance).
     * </p>
     *
     * @param productId ID de la cuenta bancaria.
     * @return Mono con la respuesta de saldo para cuentas.
     */
    private Mono<BalanceResponse> processAccountBalance(String productId) {
        return accountClient.getAccountById(productId)
                .map(acc -> new BalanceResponse(
                        acc.id(),
                        "ACCOUNT",
                        acc.balance(),    // currentBalance: Saldo contable
                        acc.balance(),    // availableAmount: Lo que puede gastar hoy
                        LocalDateTime.now() // lastUpdate
                ))
                .doOnError(e -> log.error("Error al consultar saldo de cuenta {}: {}", productId, e.getMessage()));
    }

    /**
     * Obtiene y procesa el saldo de un producto de crédito desde el Credit-Service.
     * <p>
     * Aplica la regla de negocio para tarjetas de crédito:
     * <b>Disponible (availableAmount) = Límite de Crédito - Saldo Deudor Actual</b>.
     * </p>
     *
     * @param productId ID del producto de crédito o tarjeta.
     * @return Mono con la respuesta de saldo donde se detalla la deuda y el cupo disponible.
     */
    private Mono<BalanceResponse> processCreditBalance(String productId) {
        return creditClient.getCreditById(productId)
                .map(credit -> {
                    // Cálculo de cupo disponible: Límite - Deuda
                    BigDecimal available = credit.limit().subtract(credit.balanceDue());

                    return new BalanceResponse(
                            credit.id(),
                            "CREDIT",
                            credit.balanceDue(), // currentBalance: Representa la deuda actual
                            available,           // availableAmount: Cupo restante para gastar
                            LocalDateTime.now()  // lastUpdate
                    );
                })
                .doOnError(e -> log.error("Error al consultar saldo de crédito {}: {}", productId, e.getMessage()));
    }

    @Override
    public Mono<TransactionResponse> transfer(TransferRequest request) {
        log.info("Iniciando proceso de transferencia desde {} hacia {}",
                request.sourceAccountNumber(), request.targetAccountNumber());

        return findAndValidateAccounts(request)
                .flatMap(tuple -> {
                    AccountExternalResponse source = tuple.getT1();
                    AccountExternalResponse target = tuple.getT2();

                    return checkSourceBalance(source, request.amount())
                            .then(processTransfer(source, target, request));
                });
    }

    /**
     * Busca ambas cuentas en paralelo y valida su existencia.
     */
    private Mono<Tuple2<AccountExternalResponse, AccountExternalResponse>> findAndValidateAccounts(TransferRequest request) {
        return Mono.zip(
                accountClient.findByAccountNumber(request.sourceAccountNumber()),
                accountClient.findByAccountNumber(request.targetAccountNumber())
        ).switchIfEmpty(Mono.error(new TransactionException("Una o ambas cuentas no existen", HttpStatus.NOT_FOUND)));
    }

    /**
     * Valida si el saldo es suficiente para cubrir el monto (transferencia sin comisión).
     */
    private Mono<Void> checkSourceBalance(AccountExternalResponse source, BigDecimal amount) {
        if (source.balance().compareTo(amount) < 0) {
            log.error("Saldo insuficiente en cuenta {}. Saldo actual: {}, Requerido: {}",
                    source.accountNumber(), source.balance(), amount);
            return Mono.error(new TransactionException("Saldo insuficiente en cuenta origen", HttpStatus.BAD_REQUEST));
        }
        return Mono.empty();
    }

    /**
     * Orquesta la actualización de balances y la persistencia de la auditoría.
     */
    private Mono<TransactionResponse> processTransfer(AccountExternalResponse source,
                                                      AccountExternalResponse target,
                                                      TransferRequest request) {
        // Defensa contra Null: Si el contador es null, tratamos como 0
        int nextSourceCount = (source.transactionCount() != null ? source.transactionCount() : 0) + 1;
        int nextTargetCount = (target.transactionCount() != null ? target.transactionCount() : 0) + 1;

        BigDecimal sourceNewBalance = source.balance().subtract(request.amount());
        BigDecimal targetNewBalance = target.balance().add(request.amount());

        // Encadenamiento de operaciones externas y locales
        return accountClient.updateAccountState(source.id(), sourceNewBalance, nextSourceCount)
                .then(accountClient.updateAccountState(target.id(), targetNewBalance, nextTargetCount))
                .then(saveAuditTransaction(source, target, request, sourceNewBalance));
    }

    /**
     * Crea y persiste el registro de la transacción usando el Mapper.
     */
    private Mono<TransactionResponse> saveAuditTransaction(AccountExternalResponse source,
                                                           AccountExternalResponse target,
                                                           TransferRequest request,
                                                           BigDecimal balanceAfter) {
        return Mono.fromCallable(() -> {
                    Transaction entity = mapper.toTransferEntity(request, source.id(), target.id(), balanceAfter);
                    entity.setTransactionDate(LocalDateTime.now());
                    return entity;
                })
                .flatMap(repository::save)
                .map(mapper::toResponse)
                .doOnSuccess(tx -> log.info("Transferencia registrada exitosamente. ID: {}", tx.id()));
    }

    @Override
    public Mono<ProductReportResponse> generateReport(String productId, LocalDate startDate, LocalDate endDate) {
        log.info("Generando reporte para producto: {} entre {} y {}", productId, startDate, endDate);

        // 1. Validación de lógica de negocio
        if (startDate.isAfter(endDate)) {
            return Mono.error(new TransactionException(
                    "La fecha de inicio no puede ser posterior a la fecha de fin",
                    HttpStatus.BAD_REQUEST));
        }

        // 2. Normalización de fechas para cubrir el día completo
        // startDate 2024-01-01 -> 2024-01-01T00:00:00
        LocalDateTime startDateTime = startDate.atStartOfDay();
        // endDate 2024-01-31 -> 2024-01-31T23:59:59.999999999
        LocalDateTime endDateTime = endDate.atTime(java.time.LocalTime.MAX);

        return repository.findByProductIdAndTransactionDateBetweenOrderByTransactionDateDesc(
                        productId, startDateTime, endDateTime)
                .map(mapper::toResponse)
                .collectList()
                .map(movements -> new ProductReportResponse(
                        productId,
                        startDateTime, // Mantenemos LocalDateTime en el DTO para precisión en el JSON
                        endDateTime,
                        movements
                ))
                .doOnSuccess(report -> log.info("Reporte generado exitosamente con {} movimientos", report.movements().size()));
    }

    @Override
    public Mono<LastMovementsResponse> getLast10Movements(String productId) {
        log.info("Consultando los últimos 10 movimientos para el producto: {}", productId);

        if (productId == null || productId.isBlank()) {
            return Mono.error(new TransactionException(
                    "El ID del producto no puede estar vacío",
                    HttpStatus.BAD_REQUEST));
        }

        return repository.findTop10ByProductIdOrderByTransactionDateDesc(productId)
                .map(mapper::toResponse)
                .collectList() // Transformamos el Flux en Mono<List<TransactionResponse>>
                .map(movements -> new LastMovementsResponse(productId, movements))
                .doOnSuccess(res -> log.info("Se encontraron {} movimientos", res.lastMovements().size()));
    }
}