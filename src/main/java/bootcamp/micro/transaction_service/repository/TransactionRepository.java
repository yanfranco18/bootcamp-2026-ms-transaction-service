package bootcamp.micro.transaction_service.repository;

import bootcamp.micro.transaction_service.repository.entity.Transaction;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;

@Repository
public interface TransactionRepository extends ReactiveMongoRepository<Transaction, String> {

    // Para listar el historial de transacciones de un producto (cuenta o crédito)
    Flux<Transaction> findByProductId(String productId);

    // Para filtrar por tipo (ej. ver solo depósitos)
    Flux<Transaction> findByProductIdAndType(String productId, String type);

    // Spring Data interpreta "Between" como: transactionDate >= startDate AND transactionDate <= endDate
    Flux<Transaction> findByProductIdAndTransactionDateBetweenOrderByTransactionDateDesc(
            String productId,
            LocalDateTime startDate,
            LocalDateTime endDate
    );

    Flux<Transaction> findTop10ByProductIdOrderByTransactionDateDesc(String productId);
}