package com.naturalnet.exception;

import com.naturalnet.dto.ValidationProblemDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Convierte los errores de la API (/api/...) en respuestas ProblemDetail (application/problem+json),
 * sin mostrar detalles internos como SQL o nombres de clases.
 * Los 401/403 de los filtros de seguridad los responde SecurityProblemHandlers con el mismo formato.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail noEncontrado(ResourceNotFoundException exception) {
        return problema(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(BusinessConflictException.class)
    public ProblemDetail conflicto(BusinessConflictException exception) {
        return problema(HttpStatus.CONFLICT, exception.getMessage());
    }

    /** Un campo que no pasó una regla del servicio: mismo formato que los errores de @Valid. */
    @ExceptionHandler(CampoInvalidoException.class)
    public ProblemDetail campoInvalido(CampoInvalidoException exception) {
        return new ValidationProblemDetail(problema(HttpStatus.BAD_REQUEST, "Revisa los campos indicados en errors."),
                Map.of(exception.getCampo(), List.of(exception.getMessage())));
    }

    // BadCredentialsException hereda de AuthenticationException y llega aquí desde el login.
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> autenticacion(AuthenticationException exception) {
        // Mensaje idéntico para correo desconocido y clave incorrecta.
        return ResponseEntity.status(401).header("WWW-Authenticate", "Bearer")
                .body(problema(HttpStatus.UNAUTHORIZED, "Correo o clave incorrectos."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad(DataIntegrityViolationException exception) {
        // La FK sigue protegiendo los datos si hay escrituras concurrentes.
        return problema(HttpStatus.CONFLICT, "La operación entra en conflicto con datos relacionados.");
    }

    // La clase base ya atrapa esta excepción (cuando falla un @Valid con @RequestBody);
    // aquí se cambia la respuesta para mandar los mensajes de cada campo.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        Map<String, List<String>> errores = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errores.computeIfAbsent(error.getField(), campo -> new ArrayList<>())
                    .add(error.getDefaultMessage());
        }
        ValidationProblemDetail body = new ValidationProblemDetail(
                problema(status, "Revisa los campos indicados en errors."), errores);
        return super.handleExceptionInternal(exception, body, headers, status, request);
    }

    // Punto común de los errores de Spring MVC: JSON mal escrito, parámetro con tipo incorrecto,
    // método no permitido... Se cambia el mensaje por uno seguro.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (body instanceof ValidationProblemDetail) {
            return super.handleExceptionInternal(exception, body, headers, status, request);
        }
        String detalle = switch (status.value()) {
            case 400 -> "La petición contiene datos inválidos.";
            case 404 -> "No se encontró el recurso solicitado.";
            case 405 -> "El método HTTP no está permitido para esta ruta.";
            case 406 -> "El formato de respuesta solicitado no está disponible.";
            case 415 -> "El formato del cuerpo no está soportado. Envía JSON.";
            default -> status.is5xxServerError()
                    ? "No se pudo completar la operación. Intenta nuevamente."
                    : "No se pudo procesar la petición.";
        };
        if (exception instanceof HttpMessageNotReadableException) {
            detalle = "El cuerpo debe contener un JSON válido con los tipos esperados.";
        } else if (exception instanceof TypeMismatchException) {
            detalle = "Un parámetro de ruta o consulta tiene un tipo inválido.";
        } else if (exception instanceof MissingServletRequestParameterException) {
            detalle = "Falta un parámetro de consulta obligatorio.";
        }
        ProblemDetail seguro = problema(status, detalle);
        if (status.is5xxServerError()) {
            log.error("Fallo interno. instance={}", seguro.getInstance(), exception);
        }
        // No se devuelve exception.getMessage(): podría tener SQL, clases o datos recibidos.
        return super.handleExceptionInternal(exception, seguro, headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail inesperado(Exception exception) {
        ProblemDetail body = problema(HttpStatus.INTERNAL_SERVER_ERROR,
                "No se pudo completar la operación. Intenta nuevamente.");
        // El cliente recibe solo una referencia; el detalle técnico queda en el log.
        log.error("Fallo inesperado. instance={}", body.getInstance(), exception);
        return body;
    }

    private static ProblemDetail problema(HttpStatusCode status, String detalle) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(status, detalle);
        body.setTitle(switch (status.value()) {
            case 400 -> "Petición inválida";
            case 401 -> "Autenticación requerida";
            case 404 -> "Recurso no encontrado";
            case 409 -> "Conflicto";
            case 500 -> "Error interno";
            default -> body.getTitle();
        });
        body.setType(URI.create("about:blank"));
        // instance identifica este error en el log; es una URN, no una dirección.
        body.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
        return body;
    }
}
