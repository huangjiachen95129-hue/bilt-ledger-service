package com.bilt.ledger.dto;

import java.math.BigDecimal;

public class TransferResponse {
    private String fromAccountNumber;
    private String toAccountNumber;
    private BigDecimal amountTransferred;
    private BigDecimal fromAccountNewBalance;
    private BigDecimal toAccountNewBalance;

    public String getFromAccountNumber() { return fromAccountNumber; }
    public void setFromAccountNumber(String fromAccountNumber) { this.fromAccountNumber = fromAccountNumber; }
    public String getToAccountNumber() { return toAccountNumber; }
    public void setToAccountNumber(String toAccountNumber) { this.toAccountNumber = toAccountNumber; }
    public BigDecimal getAmountTransferred() { return amountTransferred; }
    public void setAmountTransferred(BigDecimal amountTransferred) { this.amountTransferred = amountTransferred; }
    public BigDecimal getFromAccountNewBalance() { return fromAccountNewBalance; }
    public void setFromAccountNewBalance(BigDecimal fromAccountNewBalance) { this.fromAccountNewBalance = fromAccountNewBalance; }
    public BigDecimal getToAccountNewBalance() { return toAccountNewBalance; }
    public void setToAccountNewBalance(BigDecimal toAccountNewBalance) { this.toAccountNewBalance = toAccountNewBalance; }
}
