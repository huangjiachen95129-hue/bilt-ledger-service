package com.bilt.ledger.service;

import com.bilt.ledger.dto.TransferRequest;
import com.bilt.ledger.dto.TransferResponse;
import java.math.BigDecimal;

public interface LedgerService {
    TransferResponse transfer(TransferRequest request);
    BigDecimal getBalance(String accountNumber);
}
