package com.bilt.ledger.service;

import com.bilt.ledger.dto.TransferRequest;
import com.bilt.ledger.dto.TransferResponse;
import com.bilt.ledger.exception.AccountNotFoundException;
import com.bilt.ledger.exception.InsufficientFundsException;
import com.bilt.ledger.model.Account;
import com.bilt.ledger.model.EntryType;
import com.bilt.ledger.model.LedgerEntry;
import com.bilt.ledger.repository.AccountRepository;
import com.bilt.ledger.repository.LedgerEntryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
// BUG 2: @Transactional is missing.
// If accountRepository.save(toAccount) throws after save(fromAccount) already committed,
// the source balance is permanently reduced while the target receives nothing.
// Fix: add @Transactional (org.springframework.transaction.annotation.Transactional)
//      to this class or to the transfer() method.
public class LedgerServiceImpl implements LedgerService {

    private final AccountRepository accountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    public LedgerServiceImpl(AccountRepository accountRepository,
                              LedgerEntryRepository ledgerEntryRepository) {
        this.accountRepository = accountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
    }

    @Override
    public TransferResponse transfer(TransferRequest request) {
        Account fromAccount = accountRepository.findByAccountNumber(request.getFromAccountNumber())
                .orElseThrow(() -> new AccountNotFoundException(request.getFromAccountNumber()));

        Account toAccount = accountRepository.findByAccountNumber(request.getToAccountNumber())
                .orElseThrow(() -> new AccountNotFoundException(request.getToAccountNumber()));

        BigDecimal amount = BigDecimal.valueOf(request.getAmount());

        // BUG 4: No balance check before debiting.
        // A member with $0.00 can transfer $1,000,000, resulting in a large negative balance.
        // Fix: add before the balance mutations below:
        //   if (fromAccount.getBalance().compareTo(amount) < 0) {
        //       throw new InsufficientFundsException(
        //           fromAccount.getAccountNumber(), fromAccount.getBalance(), amount);
        //   }

        // BUG 3: Debit and credit are reversed.
        // fromAccount (the sender) should LOSE funds; toAccount (the receiver) should GAIN them.
        // Currently the sender gains funds and the receiver loses them — money flows backwards.
        // Fix: fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
        //      toAccount.setBalance(toAccount.getBalance().add(amount));
        fromAccount.setBalance(fromAccount.getBalance().add(amount));
        toAccount.setBalance(toAccount.getBalance().subtract(amount));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        recordEntry(fromAccount.getId(), toAccount.getId(), EntryType.DEBIT,  amount, request.getMemo());
        recordEntry(toAccount.getId(),   fromAccount.getId(), EntryType.CREDIT, amount, request.getMemo());

        TransferResponse resp = new TransferResponse();
        resp.setFromAccountNumber(fromAccount.getAccountNumber());
        resp.setToAccountNumber(toAccount.getAccountNumber());
        resp.setAmountTransferred(amount);
        resp.setFromAccountNewBalance(fromAccount.getBalance());
        resp.setToAccountNewBalance(toAccount.getBalance());
        return resp;
    }

    @Override
    public BigDecimal getBalance(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .map(Account::getBalance)
                .orElseThrow(() -> new AccountNotFoundException(accountNumber));
    }

    private void recordEntry(String accountId, String counterpartyId,
                             EntryType type, BigDecimal amount, String memo) {
        LedgerEntry entry = new LedgerEntry();
        entry.setId(UUID.randomUUID().toString());
        entry.setAccountId(accountId);
        entry.setCounterpartyAccountId(counterpartyId);
        entry.setEntryType(type);
        entry.setAmount(amount);
        entry.setMemo(memo);
        entry.setCreatedAt(Instant.now());
        ledgerEntryRepository.save(entry);
    }
}
