package com.pragma.traceability.infrastructure.exceptionhandler;

import com.pragma.traceability.domain.exception.InvalidTraceabilityEventException;
import com.pragma.traceability.domain.exception.TraceabilityEventConflictException;
import com.pragma.traceability.domain.exception.TraceabilityNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ControllerAdvisor {

    private static final String MESSAGE_KEY = "message";

    @ExceptionHandler(InvalidTraceabilityEventException.class)
    public ResponseEntity<Map<String, String>> handleInvalidEvent(
            InvalidTraceabilityEventException exception
    ) {

        return ResponseEntity.badRequest()
                .body(Map.of(MESSAGE_KEY, exception.getMessage()));
    }

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<Map<String, String>> handleInvalidRequest() {

        return ResponseEntity.badRequest()
                .body(Map.of(MESSAGE_KEY, "Invalid request body"));
    }

    @ExceptionHandler(TraceabilityEventConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflict(
            TraceabilityEventConflictException exception
    ) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of(MESSAGE_KEY, exception.getMessage()));
    }

    @ExceptionHandler(TraceabilityNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(
            TraceabilityNotFoundException exception
    ) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(MESSAGE_KEY, exception.getMessage()));
    }
}