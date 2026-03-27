# bilt-ledger-service

> **Mock Interview Repo · Difficulty: Hard · Target: 40–55 min**

Internal double-entry ledger for Bilt member point accounts. Supports peer-to-peer point transfers, balance queries, and an immutable audit trail of every debit and credit entry. Every transfer must be atomic: either both sides commit or neither does.

Five bugs are spread across the **controller, service, repository, and entity** layers. Tests fail at different depths — some loudly with exceptions, some silently with wrong values.

---

## Pre-install Checklist

| Tool | Command | Required version |
|------|---------|-----------------|
| Java | `java -version` | 17 or higher |
| Maven | `mvn -version` | 3.8 or higher |

---

## Setup

```bash
# 1. Navigate to the repo
cd ~/Documents/bilt-ledger-service

# 2. Run the tests — expect 5 failures
mvn clean test

# 3. (Optional) Start the server
mvn spring-boot:run
# → http://localhost:8080/api/v1/ledger/transfer  (POST)
# → http://localhost:8080/api/v1/ledger/balance/{accountNumber}  (GET)
# → http://localhost:8080/h2-console  (JDBC URL: jdbc:h2:mem:ledgerdb)
```

---

## Manual First Steps (Before Using Claude Code)

Work through these in order:

1. **Note which test class each failure comes from.** Open both test files before touching any source code.
   - `LedgerControllerTest` = HTTP/DTO layer bugs
   - `LedgerServiceTest` = business logic and repository bugs

2. **Start with `getBalance_knownAccount_returnsCurrentBalance` (Test 5).** It throws an `IllegalArgumentException` immediately. Read the stack trace — it names a parameter. Cross-reference it with `AccountRepository.findByAccountNumber`. Fix this first; it unblocks everything else.

3. **After fixing Test 5, run tests again.** You now have a functioning account lookup. Move to `transfer_correctlyDebitsAndCredits` (Test 3): print Alice and Bob's balances before and after the call. Which direction is money moving?

4. **For Test 4 (insufficient funds):** Does `LedgerServiceImpl.transfer` ever check whether the source account has enough balance before modifying it?

5. **For Test 1 (decimal precision):** What Java type is `TransferRequest.amount`? What happens when Jackson deserializes `150.5` into that type?

6. **Code smell to find without a failing test (Bug 2):** Is `transfer()` safe if the JVM crashes between the two `accountRepository.save()` calls? Look for `@Transactional`.

---

## API Reference

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/v1/ledger/transfer` | Transfer points between accounts |
| `GET` | `/api/v1/ledger/balance/{accountNumber}` | Get an account's current balance |

**Example transfer request:**
```json
{
  "fromAccountNumber": "ACC-001",
  "toAccountNumber": "ACC-002",
  "amount": 500,
  "memo": "April rent reimbursement"
}
```

**Example transfer response:**
```json
{
  "fromAccountNumber": "ACC-001",
  "toAccountNumber": "ACC-002",
  "amountTransferred": 500,
  "fromAccountNewBalance": 500.00,
  "toAccountNewBalance": 700.00
}
```

---

## Bug Layer Map

Use this to guide your search — one bug per layer:

| Layer | File to inspect | What to look for |
|-------|----------------|-----------------|
| Controller/DTO | `TransferRequest.java` | Field types for monetary values |
| Service (atomicity) | `LedgerServiceImpl.java` | Missing transaction annotation |
| Service (logic) | `LedgerServiceImpl.java` | Which account gets debited vs credited |
| Service (validation) | `LedgerServiceImpl.java` | Balance check before debit |
| Repository | `AccountRepository.java` | `@Param` name vs JPQL named parameter |

---

## Recommended Claude Code Usage

Work layer by layer, starting from the repository up:

```
"LedgerServiceTest.getBalance_knownAccount fails with IllegalArgumentException.
 Paste the stack trace and explain what @Param does in Spring Data JPA."
```
```
"After fixing the @Param bug, transfer_correctlyDebitsAndCredits still fails.
 Walk me through exactly what happens to fromAccount.balance in transfer()."
```
```
"How do I add an insufficient-funds guard to LedgerServiceImpl.transfer
 that throws InsufficientFundsException before any balances are modified?"
```
```
"What Java type should a monetary transfer amount be, and what happens
 when it's declared as int and the JSON contains 150.5?"
```
```
"What does @Transactional do and what is the risk of omitting it from
 a method that calls accountRepository.save() twice?"
```

---

## Project Structure

```
src/
├── main/java/com/bilt/ledger/
│   ├── BiltLedgerApplication.java
│   ├── controller/
│   │   └── LedgerController.java               ← clean
│   ├── service/
│   │   ├── LedgerService.java                  ← interface
│   │   └── LedgerServiceImpl.java              ← ⚠ 3 bugs (atomicity, logic, validation)
│   ├── repository/
│   │   ├── AccountRepository.java              ← ⚠ 1 bug (@Param mismatch)
│   │   └── LedgerEntryRepository.java          ← clean
│   ├── model/
│   │   ├── Account.java                        ← clean
│   │   ├── LedgerEntry.java                    ← clean
│   │   └── EntryType.java                      ← enum
│   ├── dto/
│   │   ├── TransferRequest.java                ← ⚠ 1 bug (field type)
│   │   └── TransferResponse.java               ← clean
│   └── exception/
│       ├── AccountNotFoundException.java
│       ├── InsufficientFundsException.java
│       └── GlobalExceptionHandler.java
└── test/java/com/bilt/ledger/
    ├── LedgerControllerTest.java               ← 2 failing tests, 1 partially failing baseline
    └── LedgerServiceTest.java                  ← 3 failing tests, 1 passing baseline
```

---

## Answer Key

> **Stop here.** Only read this after you have attempted all five tests.

<details>
<summary>Reveal answer key</summary>

| # | File | Bug | Fix |
|---|------|-----|-----|
| 1 | `TransferRequest.java` | `amount` is typed as `int` — decimal transfers are silently truncated | Change to `BigDecimal amount`; update `@Positive` to `@DecimalMin("0.01")`; update `LedgerServiceImpl` to use `request.getAmount()` directly (drop `BigDecimal.valueOf`) |
| 2 | `LedgerServiceImpl.java` | `transfer()` is not `@Transactional` — partial commits possible if second save fails | Add `@Transactional` (from `org.springframework.transaction.annotation`) to the `transfer()` method |
| 3 | `LedgerServiceImpl.java` | Debit and credit are reversed — `fromAccount` gains funds, `toAccount` loses them | `fromAccount.setBalance(fromAccount.getBalance().subtract(amount))` and `toAccount.setBalance(toAccount.getBalance().add(amount))` |
| 4 | `LedgerServiceImpl.java` | No balance check before debiting — allows negative balances | Add before balance mutation: `if (fromAccount.getBalance().compareTo(amount) < 0) throw new InsufficientFundsException(...)` |
| 5 | `AccountRepository.java` | Native SQL uses column `acct_num` — actual column is `account_number` | Change `"acct_num"` to `"account_number"` in the `@Query` value |

**Fix order:** Bug 5 (unblocks all lookups) → Bug 3 (logic, loudest wrong values) → Bug 4 (missing guard) → Bug 1 (type precision) → Bug 2 (code smell / atomicity risk).

**Note on Bug 2:** No test directly exercises partial failure — it requires simulating a mid-transfer exception. In an interview, flag it as a code review finding and explain the risk: if the JVM dies between the two `save()` calls, the debit commits but the credit does not, creating phantom fund loss.

</details>
