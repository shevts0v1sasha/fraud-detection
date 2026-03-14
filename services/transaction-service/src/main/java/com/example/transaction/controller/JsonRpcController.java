package com.example.transaction.controller;

import com.example.transaction.application.CreateTransactionCommand;
import com.example.transaction.application.TransactionApplicationService;
import com.example.transaction.exception.BusinessException;
import com.example.transaction.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Validated
@RestController
public class JsonRpcController {
    private final TransactionApplicationService transactionApplicationService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public JsonRpcController(
            TransactionApplicationService transactionApplicationService,
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.transactionApplicationService = transactionApplicationService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping("/rpc")
    public ResponseEntity<JsonRpcSuccessResponse> invoke(@Valid @RequestBody JsonRpcRequest request) {
        JsonRpcRequestContext.setRequestId(request.id());
        try {
            if (!"2.0".equals(request.jsonrpc())) {
                throw new BusinessException(ErrorCode.INVALID_REQUEST, "INVALID_JSONRPC_VERSION");
            }

            return switch (request.method()) {
                case "createTransaction" -> ResponseEntity.ok(JsonRpcSuccessResponse.of(
                        transactionApplicationService.createTransaction(toCreateTransactionCommand(request)),
                        request.id()
                ));
                case "getTransaction" -> ResponseEntity.ok(JsonRpcSuccessResponse.of(
                        transactionApplicationService.getTransaction(toGetTransactionId(request)),
                        request.id()
                ));
                case "listTransactions" -> {
                    ListTransactionsParams params = validateParams(request, ListTransactionsParams.class);
                    yield ResponseEntity.ok(JsonRpcSuccessResponse.of(
                            transactionApplicationService.listTransactions(params.accountId(), params.offset(), params.limit()),
                            request.id()
                    ));
                }
                case "cancelTransaction" -> {
                    CancelTransactionParams params = validateParams(request, CancelTransactionParams.class);
                    yield ResponseEntity.ok(JsonRpcSuccessResponse.of(
                            transactionApplicationService.cancelTransaction(params.transactionId()),
                            request.id()
                    ));
                }
                default -> throw new BusinessException(ErrorCode.INVALID_REQUEST, "METHOD_NOT_FOUND");
            };
        } finally {
            JsonRpcRequestContext.clear();
        }
    }

    private CreateTransactionCommand toCreateTransactionCommand(JsonRpcRequest request) {
        CreateTransactionParams params = validateParams(request, CreateTransactionParams.class);
        return new CreateTransactionCommand(
                params.accountId(),
                params.amount(),
                params.currency(),
                params.merchantId(),
                params.idempotencyKey()
        );
    }

    private UUID toGetTransactionId(JsonRpcRequest request) {
        GetTransactionParams params = validateParams(request, GetTransactionParams.class);
        return params.transactionId();
    }

    private <T> T validateParams(JsonRpcRequest request, Class<T> clazz) {
        T params = objectMapper.convertValue(request.params(), clazz);
        Set<ConstraintViolation<T>> violations = validator.validate(params);
        if (!violations.isEmpty()) {
            String validationMessage = violations.stream()
                    .map(v -> v.getPropertyPath() + " " + v.getMessage())
                    .collect(Collectors.joining("; "));
            throw new BusinessException(ErrorCode.INVALID_REQUEST, validationMessage);
        }
        return params;
    }
}
