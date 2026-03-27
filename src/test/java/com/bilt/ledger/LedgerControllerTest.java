package com.bilt.ledger;

import com.bilt.ledger.model.Account;
import com.bilt.ledger.repository.AccountRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class LedgerControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired AccountRepository accountRepository;
    @Autowired ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        accountRepository.save(account("ACC-001", "MBR-A", new BigDecimal("500.00")));
        accountRepository.save(account("ACC-002", "MBR-B", new BigDecimal("200.00")));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FAILING TEST 1
    // JSON sends amount=150.5 (a decimal). TransferRequest.amount is typed as int,
    // so Jackson truncates to 150 — the ledger records the wrong amount.
    // After fixing the type, fromAccount (starts $500) sends $150.50 → new balance $349.50.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void transfer_withFractionalAmount_preservesPrecision() throws Exception {
        Map<String, Object> body = Map.of(
                "fromAccountNumber", "ACC-001",
                "toAccountNumber",   "ACC-002",
                "amount",            150.5,
                "memo",              "fractional transfer"
        );

        mockMvc.perform(post("/api/v1/ledger/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromAccountNewBalance").value(349.50));
        // FAILS — int truncation + reversed logic = wrong balance
    }

    // ─────────────────────────────────────────────────────────────────────────
    // FAILING TEST 2
    // After a transfer of 100 from ACC-001 (balance $500) to ACC-002,
    // ACC-001 should have $400. The debit/credit logic is reversed.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void transfer_debitsSourceAccount() throws Exception {
        Map<String, Object> body = Map.of(
                "fromAccountNumber", "ACC-001",
                "toAccountNumber",   "ACC-002",
                "amount",            100,
                "memo",              "rent transfer"
        );

        mockMvc.perform(post("/api/v1/ledger/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromAccountNewBalance").value(400.00));
        // FAILS — fromAccountNewBalance is 600.00 (money added instead of subtracted)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PASSING BASELINE — uses accountRepository directly, not findByAccountNumber.
    // Should pass even before any bugs are fixed.
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void setUp_persistsAccounts() {
        assertThat(accountRepository.count())
                .as("Two accounts seeded in @BeforeEach should be present")
                .isEqualTo(2);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SECONDARY BASELINE (meaningful after Bug 5 is fixed)
    // ─────────────────────────────────────────────────────────────────────────
    @Test
    void transfer_unknownSourceAccount_returns404() throws Exception {
        Map<String, Object> body = Map.of(
                "fromAccountNumber", "ACC-DOES-NOT-EXIST",
                "toAccountNumber",   "ACC-002",
                "amount",            100,
                "memo",              "test"
        );

        // NOTE: this test will ERROR (500) until Bug 5 is fixed,
        // because findByAccountNumber throws a SQL error instead of returning empty.
        mockMvc.perform(post("/api/v1/ledger/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNotFound());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────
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
