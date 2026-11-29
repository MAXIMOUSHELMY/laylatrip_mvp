package com.laylatrip.common;
import com.laylatrip.auth.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice
public class GlobalExceptionHandler {
    @org.springframework.web.bind.annotation.ExceptionHandler(BadRequestException.class)
    public org.springframework.http.ResponseEntity<ApiError> badRequest(BadRequestException ex){
        return org.springframework.http.ResponseEntity.badRequest().body(ApiError.of(400,"BAD_REQUEST",ex.getMessage(),Map.of()));
    }
    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalStateException.class)
    public org.springframework.http.ResponseEntity<ApiError> illegalState(IllegalStateException ex){
        return org.springframework.http.ResponseEntity.status(409).body(ApiError.of(409,"CONFLICT",ex.getMessage(),Map.of()));
    }
    @ExceptionHandler(EmailAlreadyUsedException.class)
    ResponseEntity<ApiError> duplicate(EmailAlreadyUsedException ex){return error(HttpStatus.CONFLICT,"EMAIL_ALREADY_USED",ex.getMessage());}
    @ExceptionHandler(InvalidLoginException.class)
    ResponseEntity<ApiError> invalid(InvalidLoginException ex){return error(HttpStatus.UNAUTHORIZED,"INVALID_CREDENTIALS",ex.getMessage());}
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> malformed(HttpMessageNotReadableException ex){return error(HttpStatus.BAD_REQUEST,"MALFORMED_REQUEST","Invalid JSON request");}
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex){
        Map<String,String> errors=new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e->errors.putIfAbsent(e.getField(),e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(ApiError.of(400,"VALIDATION_ERROR","Invalid request",errors));
    }
    private ResponseEntity<ApiError> error(HttpStatus status,String code,String message){
        return ResponseEntity.status(status).body(ApiError.of(status.value(),code,message,Map.of()));
    }
}
