# Transaction Service

Este microservicio es el orquestador de operaciones financieras, encargado de gestionar transacciones para cuentas bancarias (depósitos y retiros) y productos de crédito (pagos y consumos). Implementa una arquitectura reactiva (WebFlux) para manejar la concurrencia y se comunica con otros microservicios (`account-service` y `credit-service`) para mantener la consistencia de los saldos.

## Despliegue de Base de Datos

Para ejecutar la base de datos MongoDB requerida, utiliza el siguiente comando:

```bash
docker run -d --name transaction-mongodb -p 27020:27017 -e MONGO_INITDB_ROOT_USERNAME=admin -e MONGO_INITDB_ROOT_PASSWORD=password123 mongo:latest
```

**Explicación del comando:**
- `docker run`: Crea e inicia un contenedor.
- `-d`: Ejecuta el contenedor en segundo plano (detached mode).
- `--name transaction-mongodb`: Asigna el nombre "transaction-mongodb" al contenedor.
- `-p 27020:27017`: Mapea el puerto 27020 del host al puerto 27017 del contenedor.
- `-e MONGO_INITDB_ROOT_USERNAME=admin`: Define el usuario root.
- `-e MONGO_INITDB_ROOT_PASSWORD=password123`: Define la contraseña root.
- `mongo:latest`: Utiliza la imagen oficial más reciente de MongoDB.

## Características Principales

- **Gestión de Transacciones de Cuentas**: Depósitos y retiros con validación de fondos.
- **Gestión de Transacciones de Crédito**: Pagos de deuda y consumos con validación de límite de crédito.
- **Consulta de Historial**: Recuperación de movimientos por producto.
- **Consulta de Saldo Unificada**: Endpoint único para consultar saldos y disponibles de cuentas y tarjetas.
- **Arquitectura Reactiva**: Implementado con Spring WebFlux y Project Reactor.

## Endpoints

### 1. Transacciones de Cuenta
**POST** `/api/v1/transactions/account`
- **Descripción**: Registra depósitos (`DEPOSIT`) o retiros (`WITHDRAWAL`).
- **Validaciones**: Verifica saldo suficiente para retiros.

### 2. Historial de Transacciones
**GET** `/api/v1/transactions/product/{productId}`
- **Descripción**: Obtiene la lista de transacciones realizadas sobre un producto en orden cronológico.

### 3. Pago de Crédito
**POST** `/api/v1/transactions/credit`
- **Descripción**: Registra abonos (`PAYMENT`) a una deuda.
- **Validaciones**: No permite pagar más del monto de la deuda actual.

### 4. Consumo de Crédito
**POST** `/api/v1/transactions/credit/consumption`
- **Descripción**: Registra consumos (`CONSUMPTION`) con tarjeta o crédito.
- **Validaciones**: Verifica que el consumo no exceda el límite de crédito disponible.

### 5. Consulta de Saldo
**GET** `/api/v1/transactions/balance/{productType}/{productId}`
- **Descripción**: Retorna el saldo contable y el monto disponible.
- **Tipos soportados**: `ACCOUNT`, `CREDIT`.

## Diagramas de Secuencia

Para comprender el flujo detallado de cada operación y la interacción con otros microservicios, consulta el archivo de diagramas:

[Ver Diagramas de Secuencia](diagrama-secuencia.md)
