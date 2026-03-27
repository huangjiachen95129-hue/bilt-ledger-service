package com.bilt.ledger.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public class TransferRequest {

    @NotBlank(message = "fromAccountNumber is required")
    private String fromAccountNumber;

    @NotBlank(message = "toAccountNumber is required")
    private String toAccountNumber;

    // BUG 1: amount is typed as int — fractional point transfers (e.g. 150.5) are silently truncated to 150.
    // Fix: change to BigDecimal and update @Positive to @DecimalMin("0.01").
    @Positive(message = "amount must be positive")
    private int amount;

    private String memo;

    public String getFromAccountNumber() { return fromAccountNumber; }
    public void setFromAccountNumber(String fromAccountNumber) { this.fromAccountNumber = fromAccountNumber; }
    public String getToAccountNumber() { return toAccountNumber; }
    public void setToAccountNumber(String toAccountNumber) { this.toAccountNumber = toAccountNumber; }
    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }
    public String getMemo() { return memo; }
    public void setMemo(String memo) { this.memo = memo; }
}
