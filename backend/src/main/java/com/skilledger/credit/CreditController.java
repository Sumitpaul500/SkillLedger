package com.skilledger.credit;

import com.skilledger.common.ApiResponse;
import com.skilledger.model.CreditAccount;
import com.skilledger.model.LedgerTransaction;
import com.skilledger.repository.CreditAccountRepository;
import com.skilledger.repository.LedgerTransactionRepository;
import com.skilledger.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/credits")
public class CreditController {

    private final CreditAccountRepository creditAccountRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final UserRepository userRepository;

    public CreditController(CreditAccountRepository creditAccountRepository,
                            LedgerTransactionRepository ledgerTransactionRepository,
                            UserRepository userRepository) {
        this.creditAccountRepository = creditAccountRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
        this.userRepository = userRepository;
    }

    private UUID getCurrentUserId(Authentication auth) {
        String email = ((UserDetails) auth.getPrincipal()).getUsername();
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    @GetMapping("/balance")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getBalance(Authentication auth) {
        UUID userId = getCurrentUserId(auth);
        CreditAccount account = creditAccountRepository.findByUserId(userId).orElseThrow();
        Map<String, Object> balance = new HashMap<>();
        balance.put("availableCredits", account.getAvailableCredits());
        balance.put("reservedCredits", account.getReservedCredits());
        balance.put("totalCredits", account.getAvailableCredits() + account.getReservedCredits());
        balance.put("updatedAt", account.getUpdatedAt());
        return ResponseEntity.ok(ApiResponse.ok(balance));
    }

    @GetMapping("/ledger")
    public ResponseEntity<ApiResponse<List<LedgerTransaction>>> getLedger(Authentication auth) {
        UUID userId = getCurrentUserId(auth);
        List<LedgerTransaction> transactions = ledgerTransactionRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return ResponseEntity.ok(ApiResponse.ok(transactions));
    }
}
