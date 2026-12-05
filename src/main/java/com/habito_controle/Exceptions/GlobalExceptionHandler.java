package com.habito_controle.Exceptions;

import com.habito_controle.Enums.Codes;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
  public record ErrorResponse(int status, Codes codes, LocalDateTime timestamp){}
  public record ValidationErrorResponse(int status, List<String> errors, LocalDateTime timestamp) {}

  private ResponseEntity<ErrorResponse> build(HttpStatus status, Codes codes){
    return ResponseEntity.status(status).body(new ErrorResponse(status.value(), codes, LocalDateTime.now()));
  }

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ErrorResponse> handleApiException(ApiException error){
    return build(error.getStatus(), error.getCode());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ValidationErrorResponse> handleValidation(MethodArgumentNotValidException error){
    List<String> messages = error.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(fieldError -> fieldError.getDefaultMessage())
            .toList();

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ValidationErrorResponse(HttpStatus.BAD_REQUEST.value(), messages, LocalDateTime.now()));
  }

  @ExceptionHandler(EmailAlreadyExistsException.class)
  public ResponseEntity<ErrorResponse> handleEmailAlreadyExists(
          EmailAlreadyExistsException error) {

    return build(HttpStatus.CONFLICT, error.getCode());
  }

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException error) {
    return build(error.getStatus(), error.getCode());
  }

  @ExceptionHandler(TooManyAttemptsException.class)
  public ResponseEntity<ErrorResponse> handleTooManyAttempts(TooManyAttemptsException error) {
    return build(error.getStatus(), error.getCode());
  }
}