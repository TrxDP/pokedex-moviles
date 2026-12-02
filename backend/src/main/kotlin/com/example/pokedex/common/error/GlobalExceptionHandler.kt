package com.example.pokedex.common.error

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

/**
 * Traduce cualquier excepción que salga de un controlador al formato de error unificado (C.2).
 * Nunca devuelve stack traces al cliente.
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ApiException::class)
    fun handleApiException(ex: ApiException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(ex.errorCode, ex.message, request)

    /** Bean Validation sobre un @RequestBody (@Valid). */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleBodyValidation(ex: MethodArgumentNotValidException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val details = ex.bindingResult.fieldErrors.map {
            FieldErrorDetail(it.field, it.defaultMessage ?: "is invalid")
        }
        return build(ErrorCode.VALIDATION_ERROR, "Request validation failed.", request, details)
    }

    /** Validación de @RequestParam / @PathVariable (validación de métodos de Spring 6.1+). */
    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleMethodValidation(ex: HandlerMethodValidationException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val details = ex.parameterValidationResults.flatMap { result ->
            val name = result.methodParameter.parameterName ?: "parameter"
            result.resolvableErrors.map { FieldErrorDetail(name, it.defaultMessage ?: "is invalid") }
        }
        return build(ErrorCode.INVALID_PARAMETER, "One or more parameters are invalid.", request, details)
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(ex: ConstraintViolationException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val details = ex.constraintViolations.map {
            FieldErrorDetail(it.propertyPath.toString().substringAfterLast('.'), it.message)
        }
        return build(ErrorCode.INVALID_PARAMETER, "One or more parameters are invalid.", request, details)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(ErrorCode.MALFORMED_REQUEST, "Request body is missing or is not valid JSON.", request)

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(ex: MethodArgumentTypeMismatchException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(
            ErrorCode.INVALID_PARAMETER,
            "Parameter '${ex.name}' has an invalid value.",
            request,
            listOf(FieldErrorDetail(ex.name, "must be of type ${ex.requiredType?.simpleName ?: "valid"}")),
        )

    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun handleMissingParameter(ex: MissingServletRequestParameterException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(
            ErrorCode.INVALID_PARAMETER,
            "Required parameter '${ex.parameterName}' is missing.",
            request,
            listOf(FieldErrorDetail(ex.parameterName, "is required")),
        )

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResource(ex: NoResourceFoundException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found.", request)

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleMethodNotSupported(ex: HttpRequestMethodNotSupportedException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(ErrorCode.METHOD_NOT_ALLOWED, "HTTP method ${ex.method} is not supported for this resource.", request)

    @ExceptionHandler(HttpMediaTypeNotSupportedException::class)
    fun handleMediaType(ex: HttpMediaTypeNotSupportedException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "Content-Type is not supported. Use application/json.", request)

    /** Último recurso: se registra el stack trace en el log, pero nunca se envía al cliente. */
    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        log.error("Unexpected error on {} {}", request.method, request.requestURI, ex)
        return build(ErrorCode.INTERNAL_ERROR, "An unexpected error occurred.", request)
    }

    private fun build(
        errorCode: ErrorCode,
        message: String,
        request: HttpServletRequest,
        details: List<FieldErrorDetail> = emptyList(),
    ): ResponseEntity<ErrorResponse> =
        ResponseEntity
            .status(errorCode.status)
            .body(ErrorResponse.of(errorCode, message, request.requestURI, details))
}
