package com.foxconn.smtchangeover.exceptions;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.foxconn.smtchangeover.dto.ErrorResponse;
import com.foxconn.smtchangeover.exceptions.strategies.DefaultExeptionStrategy;
import com.foxconn.smtchangeover.exceptions.strategies.ExceptionHandlerStrategy;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.PropertyNotFoundException;
import org.hibernate.query.SyntaxException;
import org.hibernate.query.sqm.PathElementException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.transaction.TransactionSystemException;
import jakarta.persistence.RollbackException;

@Slf4j
@AllArgsConstructor
@RestControllerAdvice
public class GlobalApiExceptionHandler {

    private final List<ExceptionHandlerStrategy> strategies;
    private final DefaultExeptionStrategy defaultStrategy;


    private ResponseEntity<ErrorResponse> createErrorResponseEntity(
            String message, HttpStatus status, WebRequest request, HttpServletResponse response) {
        // Force JSON — endpoints that produce application/pdf would otherwise cause
        // HttpMediaTypeNotAcceptableException when Spring tries to write the error body.
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponse errorResponse = new ErrorResponse(
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getDescription(false).replace("uri=", "")
        );
        return new ResponseEntity<>(errorResponse, status);
    }

    // ============= HANDLERS ESPECÍFICOS PARA AUTENTICAÇÃO =============

    @ExceptionHandler(
            {
                HttpClientErrorException.Unauthorized.class,
                AuthorizationDeniedException.class
            }
    )
    public ResponseEntity<ErrorResponse> handleUnauthorized(HttpClientErrorException.Unauthorized ex, WebRequest request, HttpServletResponse response) {
        log.warn("Tentativa de login com credenciais inválidas: {}", ex.getMessage());
        return createErrorResponseEntity("Usuário e/ou senha inválido", HttpStatus.UNAUTHORIZED, request, response);
    }



    @ExceptionHandler(HttpClientErrorException.NotFound.class)
    public ResponseEntity<ErrorResponse> handleNotFoundAuth(HttpClientErrorException.NotFound ex, WebRequest request, HttpServletResponse response) {
        // Verificar se é uma requisição de autenticação baseada no path
        String path = request.getDescription(false);
        if (path.contains("/api/auth/login")) {
            log.warn("Usuário não encontrado durante login: {}", ex.getMessage());
            return createErrorResponseEntity("Usuário não encontrado", HttpStatus.NOT_FOUND, request, response);
        }

        // Para outros endpoints, usar mensagem genérica
        log.warn("Recurso não encontrado: {}", ex.getMessage());
        return createErrorResponseEntity("Não encontrado", HttpStatus.NOT_FOUND, request, response);
    }

    @ExceptionHandler(HttpClientErrorException.BadRequest.class)
    public ResponseEntity<ErrorResponse> handleBadRequestAuth(HttpClientErrorException.BadRequest ex, WebRequest request, HttpServletResponse response) {
        // Verificar se é uma requisição de autenticação baseada no path
        String path = request.getDescription(false);
        if (path.contains("/api/auth/login")) {
            log.error("Erro na solicitação de login: {}", ex.getMessage());
            return createErrorResponseEntity("Erro de solicitação", HttpStatus.BAD_REQUEST, request, response);
        }

        // Para outros endpoints, usar mensagem genérica
        log.error("Requisição inválida: {}", ex.getMessage());
        return createErrorResponseEntity("Requisição inválida", HttpStatus.BAD_REQUEST, request, response);
    }

    @ExceptionHandler({
            HttpServerErrorException.class,
            ResourceAccessException.class,
            ExternalServiceException.class
    })
    public ResponseEntity<ErrorResponse> handleExternalServiceErrors(Exception ex, WebRequest request, HttpServletResponse response) {
        // Verificar se é uma requisição de autenticação baseada no path
        String path = request.getDescription(false);
        if (path.contains("/api/auth/login")) {
            log.error("Erro de sistema durante login: {}", ex.getMessage(), ex);
            return createErrorResponseEntity("Erro de sistema", HttpStatus.INTERNAL_SERVER_ERROR, request, response);
        }

        // Para outros endpoints, usar mensagem genérica
        log.error("Erro no serviço externo: {}", ex.getMessage(), ex);
        return createErrorResponseEntity("Erro interno do servidor", HttpStatus.INTERNAL_SERVER_ERROR, request, response);
    }

    @ExceptionHandler(ApiAuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleApiAuthenticationException(ApiAuthenticationException ex, WebRequest request, HttpServletResponse response) {
        log.warn("Erro de autenticação: {}", ex.getMessage());
        return createErrorResponseEntity(ex.getMessage(), ex.getStatus(), request, response);
    }


    @ExceptionHandler({
            InvalidWorkOrderStateException.class,
            ResourceAlreadyExistsException.class,
            OptimisticLockException.class
    })
    public ResponseEntity<ErrorResponse> handleConflictResponse(Exception ex, WebRequest request, HttpServletResponse response) {
        String exceptionMessage = ex.getMessage();
        String message = (exceptionMessage == null || exceptionMessage.isEmpty())
                ? "Ocorreu um erro inesperado ao processar a solicitação"
                : exceptionMessage;

        log.error(message, ex);

        return createErrorResponseEntity(message, HttpStatus.CONFLICT, request, response);
    }

    @ExceptionHandler({
            ResourceNotFoundException.class,
            NoResourceFoundException.class,
            EntityNotFoundException.class,
            HttpRequestMethodNotSupportedException.class
    })
    public ResponseEntity<ErrorResponse> handleResourceNotFound(Exception ex, WebRequest request, HttpServletResponse response) {
        String message = strategies.stream()
                .filter(strategy -> !(strategy instanceof DefaultExeptionStrategy))
                .filter(strategy -> strategy.supports(ex))
                .findFirst()
                .orElseGet(() -> defaultStrategy)
                .handle(ex);

        log.error(message, ex);
        return createErrorResponseEntity(message, HttpStatus.NOT_FOUND, request, response);
    }

    @ExceptionHandler({
        UploadFileException.class,
        MaxUploadSizeExceededException.class,
        MethodArgumentNotValidException.class,
        HttpMessageNotReadableException.class,
        MissingServletRequestPartException.class,
        MethodArgumentTypeMismatchException.class,
        PathElementException.class,
        InvalidDataAccessApiUsageException.class,
        IllegalArgumentException.class,
        JpaSystemException.class,
        ConstraintViolationException.class,
        TransactionSystemException.class,        // Adicione esta
        RollbackException.class,                 // E esta
        SyntaxException.class,
        JsonMappingException.class,
        JsonProcessingException.class,
        DataIntegrityViolationException.class,
        PropertyNotFoundException.class,
        IllegalStateException.class,
        ResourceNotEnabled.class
})
    public ResponseEntity<ErrorResponse> handleBadRequestExceptions(Exception ex, WebRequest request, HttpServletResponse response) {
        // Primeiro tenta encontrar uma strategy para a exception atual
        String message = findAndHandleException(ex);

        // Se não encontrou, verifica as causas (para exceptions encapsuladas)
        if (message == null) {
            Throwable cause = ex.getCause();
            while (cause != null && message == null) {
                if (cause instanceof Exception causeEx) {
                    message = findAndHandleException(causeEx);
                }
                cause = cause.getCause();
            }
        }

        // Fallback para o default strategy
        if (message == null) {
            message = defaultStrategy.handle(ex);
        }

        log.error(message, ex);
        return createErrorResponseEntity(message, HttpStatus.BAD_REQUEST, request, response);
    }

    private String findAndHandleException(Exception ex) {
        return strategies.stream()
                .filter(strategy -> !(strategy instanceof DefaultExeptionStrategy))
                .filter(strategy -> strategy.supports(ex))
                .findFirst()
                .map(strategy -> strategy.handle(ex))
                .orElse(null);
    }

    @ExceptionHandler({
        UnsupportedMediaTypeException.class,
        InvalidFileExtensionException.class
    })
    public ResponseEntity<ErrorResponse> handleUnsuportedMediaType(Exception ex, WebRequest request, HttpServletResponse response) {
        String message = strategies.stream()
                .filter(strategy -> !(strategy instanceof DefaultExeptionStrategy))
                .filter(strategy -> strategy.supports(ex))
                .findFirst()
                .orElseGet(() -> defaultStrategy)
                .handle(ex);

        log.error(message, ex);
        return createErrorResponseEntity(message, HttpStatus.UNSUPPORTED_MEDIA_TYPE, request, response);
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    public ResponseEntity<ErrorResponse> handleForbiddenOperation(ForbiddenOperationException ex, WebRequest request, HttpServletResponse response) {
        return createErrorResponseEntity(ex.getMessage(), HttpStatus.FORBIDDEN, request, response);
    }

    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<ErrorResponse> handleRateLimit(RateLimitException ex, WebRequest request, HttpServletResponse response) {
        return createErrorResponseEntity(ex.getMessage(), HttpStatus.TOO_MANY_REQUESTS, request, response);
    }

    @ExceptionHandler(FirstAccessRequiredException.class)
    public ResponseEntity<ErrorResponse> handleFirstAccessRequired(FirstAccessRequiredException ex, WebRequest request, HttpServletResponse response) {
        return createErrorResponseEntity(ex.getMessage(), HttpStatus.UNPROCESSABLE_ENTITY, request, response);
    }

    @ExceptionHandler(PdfQueueFullException.class)
    public ResponseEntity<ErrorResponse> handlePdfQueueFull(PdfQueueFullException ex, WebRequest request, HttpServletResponse response) {
        return createErrorResponseEntity(ex.getMessage(), HttpStatus.SERVICE_UNAVAILABLE, request, response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, WebRequest request, HttpServletResponse response) {
        log.error("Erro inesperado: {}", ex.getMessage(), ex);
        return createErrorResponseEntity(
                "Ocorreu um erro inesperado ao processar a solicitação",
                HttpStatus.INTERNAL_SERVER_ERROR,
                request,
                response
        );
    }
}