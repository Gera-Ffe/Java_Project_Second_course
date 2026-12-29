package Project.Tests_application.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(Exceptions.NotFoundException.class)
    public ResponseEntity<?> notFound(Exceptions.NotFoundException e) {
        return ResponseEntity.status(404).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(Exceptions.ForbiddenException.class)
    public ResponseEntity<?> forbidden(Exceptions.ForbiddenException e) {
        return ResponseEntity.status(403).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(Exceptions.ConflictException.class)
    public ResponseEntity<?> conflict(Exceptions.ConflictException e) {
        return ResponseEntity.status(409).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(Exceptions.BadRequestException.class)
    public ResponseEntity<?> badRequest(Exceptions.BadRequestException e) {
        return ResponseEntity.status(400).body(Map.of("error", e.getMessage()));
    }
}