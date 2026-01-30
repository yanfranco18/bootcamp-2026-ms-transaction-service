# Diagramas de Secuencia - Transaction Service

## 1. Procesar Transacción de Cuenta (Depósito/Retiro)
**Endpoint:** `POST /api/v1/transactions/account`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Cliente
    participant Controller as TransactionController
    participant Service as TransactionService
    participant AccountClient as Account-Service Client
    participant Repo as TransactionRepository

    Client->>Controller: POST /account (TransactionRequest)
    activate Controller
    Controller->>Service: createAccountTransaction(request)
    activate Service
    
    Service->>AccountClient: getAccountById(productId)
    activate AccountClient
    AccountClient-->>Service: AccountExternalResponse (details)
    deactivate AccountClient

    Service->>Service: processTransactionBySide(account, request)
    Note right of Service: Calcula nuevo saldo (Deposit/Withdrawal)

    Service->>Repo: save(Transaction)
    activate Repo
    Repo-->>Service: Transaction (saved)
    deactivate Repo

    Service->>AccountClient: updateBalance(accountId, newBalance)
    activate AccountClient
    AccountClient-->>Service: Void (Success)
    deactivate AccountClient

    Service-->>Controller: TransactionResponse
    deactivate Service
    Controller-->>Client: 201 Created (TransactionResponse)
    deactivate Controller
```

## 2. Consultar Historial por Producto
**Endpoint:** `GET /api/v1/transactions/product/{productId}`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Cliente
    participant Controller as TransactionController
    participant Service as TransactionService
    participant Repo as TransactionRepository
    participant Mapper as TransactionMapper

    Client->>Controller: GET /product/{productId}
    activate Controller
    Controller->>Service: findByProductId(productId)
    activate Service
    
    Service->>Repo: findByProductId(productId)
    activate Repo
    Repo-->>Service: Flux<Transaction>
    deactivate Repo

    Service->>Mapper: toResponse(Transaction)
    Service-->>Controller: Flux<TransactionResponse>
    deactivate Service
    Controller-->>Client: 200 OK (List of Transactions)
    deactivate Controller
```

## 3. Procesar Pago de Crédito
**Endpoint:** `POST /api/v1/transactions/credit`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Cliente
    participant Controller as TransactionController
    participant Service as TransactionService
    participant CreditClient as Credit-Service Client
    participant Repo as TransactionRepository

    Client->>Controller: POST /credit (TransactionRequest)
    activate Controller
    Controller->>Service: createCreditTransaction(request)
    activate Service
    
    Service->>CreditClient: getCreditById(productId)
    activate CreditClient
    CreditClient-->>Service: CreditExternalResponse
    deactivate CreditClient

    Service->>Service: validateAndCalculateDebt(credit, request)
    Note right of Service: Valida que pago <= deuda

    Service->>Repo: save(Transaction)
    activate Repo
    Repo-->>Service: Transaction (saved)
    deactivate Repo

    Service->>CreditClient: updateBalance(creditId, newBalance)
    activate CreditClient
    CreditClient-->>Service: Void (Success)
    deactivate CreditClient

    Service-->>Controller: TransactionResponse
    deactivate Service
    Controller-->>Client: 201 Created (TransactionResponse)
    deactivate Controller
```

## 4. Procesar Consumo de Tarjeta
**Endpoint:** `POST /api/v1/transactions/credit/consumption`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Cliente
    participant Controller as TransactionController
    participant Service as TransactionService
    participant CreditClient as Credit-Service Client
    participant Repo as TransactionRepository

    Client->>Controller: POST /credit/consumption (TransactionRequest)
    activate Controller
    Controller->>Service: createCreditConsumption(request)
    activate Service
    
    Service->>CreditClient: getCreditById(productId)
    activate CreditClient
    CreditClient-->>Service: CreditExternalResponse
    deactivate CreditClient

    Service->>Service: validateCreditLimit(credit, request)
    Note right of Service: Verifica (Deuda + Consumo) <= Límite

    alt Límite Excedido
        Service-->>Controller: Error (Límite insuficiente)
        Controller-->>Client: 400 Bad Request
    else Límite OK
        Service->>Repo: save(Transaction)
        activate Repo
        Repo-->>Service: Transaction (saved)
        deactivate Repo

        Service->>CreditClient: updateBalance(creditId, newBalance)
        activate CreditClient
        CreditClient-->>Service: Void (Success)
        deactivate CreditClient

        Service-->>Controller: TransactionResponse
        deactivate Service
        Controller-->>Client: 201 Created (TransactionResponse)
        deactivate Controller
    end
```

## 5. Consultar Saldo Consolidado
**Endpoint:** `GET /api/v1/transactions/balance/{productType}/{productId}`

```mermaid
sequenceDiagram
    autonumber
    actor Client as Cliente
    participant Controller as TransactionController
    participant Service as TransactionService
    participant AccountClient as Account-Service Client
    participant CreditClient as Credit-Service Client

    Client->>Controller: GET /balance/{productType}/{productId}
    activate Controller
    Controller->>Service: getBalance(productType, productId)
    activate Service
    
    alt productType == ACCOUNT
        Service->>AccountClient: getAccountById(productId)
        activate AccountClient
        AccountClient-->>Service: AccountExternalResponse
        deactivate AccountClient
        Note right of Service: Disponible = Saldo Actual
    else productType == CREDIT
        Service->>CreditClient: getCreditById(productId)
        activate CreditClient
        CreditClient-->>Service: CreditExternalResponse
        deactivate CreditClient
        Note right of Service: Disponible = Límite - Deuda
    end

    Service-->>Controller: BalanceResponse
    deactivate Service
    Controller-->>Client: 200 OK (BalanceResponse)
    deactivate Controller
```
