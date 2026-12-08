package com.satyam.auditapi.controller;

import com.satyam.auditapi.dto.TransactionRequest;
import com.satyam.auditapi.entity.FinancialTransaction;
import com.satyam.auditapi.service.TransactionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<FinancialTransaction> create(@Valid @RequestBody TransactionRequest request,
                                                       Authentication authentication,
                                                       HttpServletRequest httpRequest) {
        FinancialTransaction created = transactionService.createTransaction(
                authentication.getName(), request, httpRequest.getRemoteAddr()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/my")
    public ResponseEntity<List<FinancialTransaction>> myTransactions(Authentication authentication) {
        return ResponseEntity.ok(transactionService.getUserTransactions(authentication.getName()));
    }
}
