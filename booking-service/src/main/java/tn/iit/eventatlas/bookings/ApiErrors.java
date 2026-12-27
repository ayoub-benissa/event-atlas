package tn.iit.eventatlas.bookings;

import java.util.LinkedHashMap;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.slf4j.LoggerFactory;

@RestControllerAdvice
class ApiErrors {
    record Problem(int status, String message, Map<String, String> errors) {}

    @ExceptionHandler(Exception.class)
    ResponseEntity<Problem> handle(Exception ex) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        String message;
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex instanceof ResponseStatusException e) {
            status = HttpStatus.valueOf(e.getStatusCode().value());
            message = e.getReason();
        } else if (ex instanceof MethodArgumentNotValidException e) {
            message = "Validation failed";
            for (var field : e.getBindingResult().getFieldErrors()) {
                errors.putIfAbsent(field.getField(), field.getDefaultMessage());
            }
        } else if (ex instanceof HttpMessageNotReadableException) {
            message = "Malformed JSON request";
        } else if (ex instanceof ConstraintViolationException || ex instanceof MethodArgumentTypeMismatchException) {
            message = "Use positive integer identifiers";
        } else if (ex instanceof DataIntegrityViolationException) {
            status = HttpStatus.CONFLICT;
            message = "A record with these details already exists";
        } else if (ex instanceof ErrorResponse e) {
            status = HttpStatus.valueOf(e.getStatusCode().value());
            message = status.getReasonPhrase();
        } else {
            LoggerFactory.getLogger(ApiErrors.class).error("Request failed", ex);
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            message = "Request could not be completed";
        }
        return ResponseEntity.status(status).body(new Problem(status.value(), message, errors));
    }
}
