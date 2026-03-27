package com.bilt.ledger.controller;

import com.bilt.ledger.dto.TransferRequest;
import com.bilt.ledger.dto.TransferResponse;
import com.bilt.ledger.service.LedgerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        return ResponseEntity.ok(ledgerService.transfer(request));
    }

    @GetMapping("/balance/{accountNumber}")
    public ResponseEntity<Map<String, Object>> balance(@PathVariable String accountNumber) {
        BigDecimal balance = ledgerService.getBalance(accountNumber);
        return ResponseEntity.ok(Map.of("accountNumber", accountNumber, "balance", balance));
    }
}
