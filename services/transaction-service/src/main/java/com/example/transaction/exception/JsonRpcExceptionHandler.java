package com.example.transaction.exception;

import com.example.transaction.controller.JsonRpcErrorResponse;
import com.example.transaction.controller.JsonRpcRequestContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class JsonRpcExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<JsonRpcErrorResponse> handleBusiness(BusinessException ex) {
        return ResponseEntity.ok(JsonRpcErrorResponse.of(ex.getErrorCode().code(), ex.getMessage(), JsonRpcRequestContext.getRequestId()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<JsonRpcErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(JsonRpcErrorResponse.of(ErrorCode.INVALID_REQUEST.code(), "INVALID_REQUEST", JsonRpcRequestContext.getRequestId()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<JsonRpcErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(JsonRpcErrorResponse.of(ErrorCode.INVALID_REQUEST.code(), "INVALID_REQUEST", JsonRpcRequestContext.getRequestId()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<JsonRpcErrorResponse> handleUnknown(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(JsonRpcErrorResponse.of(ErrorCode.INVALID_REQUEST.code(), "INTERNAL_ERROR", JsonRpcRequestContext.getRequestId()));
    }
}
