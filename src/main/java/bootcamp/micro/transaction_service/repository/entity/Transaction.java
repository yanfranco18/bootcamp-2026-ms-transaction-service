package bootcamp.micro.transaction_service.repository.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "transactions")
public class Transaction {
    @Id
    private String id;
    private String productType; // ACCOUNT o CREDIT
    @Indexed
    private String productId;   // ID de la cuenta o del crédito
    // --- NUEVOS CAMPOS PARA TRANSFERENCIAS ---
    private String targetProductId;  // ID de la cuenta contraparte
    private String targetAccountNumber; // Número de cuenta visible de la contraparte
    private String type;        // DEPOSIT, WITHDRAWAL, PAYMENT
    private BigDecimal amount;
    private BigDecimal fee;           // La comisión cobrada en este movimiento
    private BigDecimal balanceAfter;  // El saldo resultante después de la operación
    private String description;
    @Indexed
    private LocalDateTime transactionDate;
}
