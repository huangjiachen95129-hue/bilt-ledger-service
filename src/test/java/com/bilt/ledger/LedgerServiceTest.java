package com.bilt.ledger;

import com.bilt.ledger.dto.TransferRequest;
import com.bilt.ledger.dto.TransferResponse;
import com.bilt.ledger.exception.InsufficientFundsException;
import com.bilt.ledger.model.Account;
import com.bilt.ledger.repository.AccountRepository;
import com.bilt.ledger.service.LedgerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class LedgerServiceTest {

    @Autowired LedgerService ledgerService;
    @Autowired AccountRepository accountRepository;

    @BeforeEach
    void setUp() {
        accountRepository.save(account("ALICE-001", "MBR-ALICE", new BigDecimal("1000.00")));
        accountRepository.save(account("BOB-001",   "MBR-BOB",   new BigDecimal("0.00")));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FAILING TEST 3
    // Transferring 300 from Alice (balance $1,000) to Bob (balance $0):
    //   Alice expected: $1,000 - $300 = $700
    //   Bob   expected: $0    + $300 = $300
    // The debit/credit logic is backwards.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void transfer_correctlyDebitsAndCredits() {
        TransferResponse resp = ledgerService.transfer(request("ALICE-001", "BOB-001", 300));

        assertThat(resp.getFromAccountNewBalance())
                .as("Alice sends 300 — her balance should drop to 700")
                .isEqualByComparingTo("700.00");   // FAILS — gets 1300.00 (reversed)

        assertThat(resp.getToAccountNewBalance())
                .as("Bob receives 300 — his balance should be 300")
                .isEqualByComparingTo("300.00");   // FAILS — gets -300.00 (reversed)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FAILING TEST 4
    // Trying to transfer more than Alice's $1,000 balance should fail with
    // InsufficientFundsException before any balances are modified.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void transfer_insufficientFunds_throwsBeforeModifyingBalances() {
        assertThatThrownBy(() -> ledgerService.transfer(request("ALICE-001", "BOB-001", 5000)))
                .isInstanceOf(InsufficientFundsException.class);
        // FAILS — no exception thrown, Alice's balance goes to -4000 (or +6000 due to Bug 3)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FAILING TEST 5
    // getBalance is a basic lookup. It fails immediately due to the @Param
    // mismatch in AccountRepository.findByAccountNumber.
    // Fix this test first — it unblocks all other service-layer tests.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void getBalance_knownAccount_returnsCurrentBalance() {
        BigDecimal balance = ledgerService.getBalance("ALICE-001");

        assertThat(balance)
                .as("Alice's opening balance should be $1,000.00")
                .isEqualByComparingTo("1000.00");
        // FAILS — JdbcSQLSyntaxErrorException: Column "ACCT_NUM" not found in accounts table
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PASSING BASELINE — does NOT call findByAccountNumber, so it passes
    // even before Bug 5 (the SQL column bug) is fixed.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void setUp_persistsAccounts() {
        // accountRepository.count() uses a generated COUNT query, not findByAccountNumber.
        assertThat(accountRepository.count())
                .as("Two accounts should be seeded in @BeforeEach")
                .isEqualTo(2);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SECONDARY BASELINE (only meaningful after Bug 5 is fixed)
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void getBalance_unknownAccount_throwsAccountNotFoundException() {
        assertThatThrownBy(() -> ledgerService.getBalance("DOES-NOT-EXIST"))
                .isInstanceOf(com.bilt.ledger.exception.AccountNotFoundException.class);
        // NOTE: this test will ERROR (not just fail) until Bug 5 is fixed,
        // because findByAccountNumber throws JdbcSQLSyntaxErrorException instead of
        // returning Optional.empty(). That is expected — fix Bug 5 first.
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────
    private TransferRequest request(String from, String to, int amount) {
        TransferRequest r = new TransferRequest();
        r.setFromAccountNumber(from);
        r.setToAccountNumber(to);
        r.setAmount(amount);
        r.setMemo("test transfer");
        return r;
    }

    private Account account(String number, String memberId, BigDecimal balance) {
        Account a = new Account();
        a.setId(UUID.randomUUID().toString());
        a.setAccountNumber(number);
        a.setMemberId(memberId);
        a.setBalance(balance);
        a.setCreatedAt(Instant.now());
        return a;
    }
}
