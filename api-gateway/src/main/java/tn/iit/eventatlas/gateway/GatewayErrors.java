package tn.iit.eventatlas.gateway;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.*;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
class GatewayErrors implements ErrorWebExceptionHandler {
    private final ObjectMapper json;

    GatewayErrors(ObjectMapper json) { this.json = json; }

    record Problem(int status, String message, Map<String, String> errors) {}

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable failure) {
        var response = exchange.getResponse();
        if (response.isCommitted()) return Mono.error(failure);

        HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
        if (failure instanceof ResponseStatusException e && e.getStatusCode().is4xxClientError()) {
            status = HttpStatus.valueOf(e.getStatusCode().value());
        }
        String message = status.is5xxServerError() ? "Service unavailable" : status.getReasonPhrase();
        var problem = new Problem(status.value(), message, Map.of());
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        try {
            var buffer = response.bufferFactory().wrap(json.writeValueAsBytes(problem));
            return response.writeWith(Mono.just(buffer));
        } catch (JsonProcessingException e) {
            return Mono.error(e);
        }
    }
}
