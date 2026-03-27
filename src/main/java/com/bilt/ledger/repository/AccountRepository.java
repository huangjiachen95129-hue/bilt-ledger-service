package com.bilt.ledger.repository;

import com.bilt.ledger.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {

    // BUG 5: native SQL references column "acct_num" — the actual column is "account_number".
    // H2 throws JdbcSQLSyntaxErrorException at runtime: Column "ACCT_NUM" not found.
    // Fix: change "acct_num" to "account_number" in the query string.
    @Query(value = "SELECT * FROM accounts WHERE acct_num = :accountNumber", nativeQuery = true)
    Optional<Account> findByAccountNumber(@Param("accountNumber") String accountNumber);
}
