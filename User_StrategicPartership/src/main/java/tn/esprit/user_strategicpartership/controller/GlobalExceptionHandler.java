package tn.esprit.user_strategicpartership.controller;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.util.HashMap;
import java.util.Map;
import tn.esprit.user_strategicpartership.dto.ErrorResponse;

@lombok.extern.slf4j.Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationExceptions(
      MethodArgumentNotValidException ex, WebRequest request) {

    Map<String, String> errors = new HashMap<>();
    ex.getBindingResult().getFieldErrors().forEach(error ->
        errors.put(error.getField(), error.getDefaultMessage()));

    ErrorResponse response = new ErrorResponse(
        HttpStatus.BAD_REQUEST.value(),
        "Validation Error",
        errors.toString(),
        request.getDescription(false)
    );

    return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGlobalException(
      Exception ex, WebRequest request) {

    // Exceptions qui portent déjà leur statut HTTP (route inconnue → 404, ResponseStatusException → 409…) :
    // on garde ce statut au lieu de tout transformer en 500.
    if (ex instanceof org.springframework.web.ErrorResponse error) {
      int status = error.getStatusCode().value();
      return ResponseEntity.status(status).body(new ErrorResponse(
          status,
          HttpStatus.valueOf(status).getReasonPhrase(),
          error.getBody().getDetail(),
          request.getDescription(false)));
    }

    // Le détail reste dans les journaux : renvoyé au client, il révélerait l'intérieur du service.
    log.error("Erreur inattendue sur {}", request.getDescription(false), ex);
    ErrorResponse response = new ErrorResponse(
        HttpStatus.INTERNAL_SERVER_ERROR.value(),
        "Internal Server Error",
        "Erreur interne",
        request.getDescription(false)
    );

    return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
  }
}