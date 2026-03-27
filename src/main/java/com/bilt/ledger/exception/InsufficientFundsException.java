package com.bilt.ledger.exception;

import java.math.BigDecimal;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String accountNumber, BigDecimal balance, BigDecimal requested) {
        super(String.format(
            "Account %s has insufficient funds: balance=%s, requested=%s",
            accountNumber, balance.toPlainString(), requested.toPlainString()
        ));
    }
}
