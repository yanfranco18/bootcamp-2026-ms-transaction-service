package bootcamp.micro.transaction_service.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import org.springframework.web.server.ServerWebInputException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 1. Errores de Negocio (Saldo insuficiente, etc.)
    @ExceptionHandler(TransactionException.class)
    public ResponseEntity<ErrorResponse> handleTransactionException(TransactionException ex) {
        log.error("Error de negocio: {}", ex.getMessage());
        ErrorResponse error = new ErrorResponse(
                ex.getStatus().value(),
                ex.getMessage(),
                LocalDateTime.now(),
                Collections.emptyList()
        );
        return new ResponseEntity<>(error, ex.getStatus());
    }

    // 2. Errores de Validación (@Valid) - ESTE ES EL QUE NECESITAS
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ErrorResponse> handleValidationExceptions(WebExchangeBindException ex) {
        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.toList());

        log.error("Errores de validación: {}", errors);

        ErrorResponse error = new ErrorResponse(
                ex.getStatusCode().value(),
                "Error de validación de datos", // Tu mensaje personalizado
                LocalDateTime.now(),
                errors // Aquí van los detalles como "amount: El monto debe ser mayor a cero"
        );
        return new ResponseEntity<>(error, ex.getStatusCode());
    }

    // 3. Error de conversión de tipos (Parámetros de URL inválidos)
    @ExceptionHandler(ServerWebInputException.class)
    public ResponseEntity<ErrorResponse> handleServerWebInputException(ServerWebInputException ex) {
        log.error("Error en parámetros de entrada: {}", ex.getReason());

        String detail = "Formato de datos inválido. Recuerde usar el formato YYYY-MM-DD para fechas.";

        // Intentamos extraer información más específica si existe
        if (ex.getCause() instanceof org.springframework.core.convert.ConversionFailedException) {
            detail = "Error de conversión: El valor enviado no es válido para el tipo de dato requerido.";
        }

        ErrorResponse error = new ErrorResponse(
                HttpStatus.BAD_REQUEST.value(),
                detail,
                LocalDateTime.now(),
                Collections.singletonList(ex.getReason())
        );
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    // 4. Error de Recurso No Encontrado (404 personalizado)
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFoundException(NoResourceFoundException ex) {
        log.error("Recurso no encontrado: {}", ex.getMessage());

        ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                "El recurso solicitado no existe. Verifique que el ID del producto esté incluido en la URL.",
                LocalDateTime.now(),
                Collections.singletonList(ex.getMessage())
        );
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }
}