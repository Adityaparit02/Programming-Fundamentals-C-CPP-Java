package com.marvellous.MarvellousFullStackPortal.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

// Turns every error into the same clean JSON shape the frontend can show
@RestControllerAdvice
public class GlobalExceptionHandler
{
    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String message)
    {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", status.value());
        map.put("error", status.getReasonPhrase());
        map.put("message", message);
        map.put("timestamp", Instant.now().toString());
        return new ResponseEntity<>(map, status);
    }

    @ExceptionHandler(BatchNotFoundException.class)
    public ResponseEntity<Map<String, Object>> notFound(BatchNotFoundException e)
    {
        return body(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(StudentNotFoundException.class)
    public ResponseEntity<Map<String, Object>> studentNotFound(StudentNotFoundException e)
    {
        return body(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(InvalidBatchException.class)
    public ResponseEntity<Map<String, Object>> invalid(InvalidBatchException e)
    {
        return body(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(BatchConflictException.class)
    public ResponseEntity<Map<String, Object>> conflict(BatchConflictException e)
    {
        return body(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> unreadable(HttpMessageNotReadableException e)
    {
        return body(HttpStatus.BAD_REQUEST, "Request body is not valid JSON for a batch");
    }
}
