package com.skilledger.auth;

import com.skilledger.auth.dto.AuthResponse;
import com.skilledger.auth.dto.LoginRequest;
import com.skilledger.auth.dto.RegisterRequest;
import com.skilledger.exception.InvalidOperationException;
import com.skilledger.model.CreditAccount;
import com.skilledger.model.LedgerTransaction;
import com.skilledger.model.User;
import com.skilledger.repository.CreditAccountRepository;
import com.skilledger.repository.LedgerTransactionRepository;
import com.skilledger.repository.UserRepository;
import com.skilledger.security.JwtUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private static final int INITIAL_REGISTRATION_CREDITS = 5;

    private final UserRepository userRepository;
    private final CreditAccountRepository creditAccountRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository,
                       CreditAccountRepository creditAccountRepository,
                       LedgerTransactionRepository ledgerTransactionRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils,
                       AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.creditAccountRepository = creditAccountRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new InvalidOperationException("Email address is already registered: " + request.getEmail());
        }

        // Create user
        User user = new User(
                request.getEmail().toLowerCase().trim(),
                passwordEncoder.encode(request.getPassword()),
                request.getFullName().trim()
        );
        if (request.getHeadline() != null) {
            user.setHeadline(request.getHeadline().trim());
        }
        user = userRepository.save(user);

        // Create credit account with initial bonus credits
        CreditAccount creditAccount = new CreditAccount(user, INITIAL_REGISTRATION_CREDITS);
        creditAccountRepository.save(creditAccount);

        // Record welcome bonus ledger entry
        String txnId = "BONUS-WELCOME-" + user.getId();
        LedgerTransaction bonusTx = new LedgerTransaction(
                txnId, user, null,
                LedgerTransaction.TransactionType.BONUS,
                INITIAL_REGISTRATION_CREDITS,
                INITIAL_REGISTRATION_CREDITS,
                "Welcome bonus credits for joining SkillLedger"
        );
        ledgerTransactionRepository.save(bonusTx);

        String token = jwtUtils.generateToken(user.getEmail());
        return buildAuthResponse(token, user, INITIAL_REGISTRATION_CREDITS);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail().toLowerCase().trim(),
                        request.getPassword()
                )
        );

        String token = jwtUtils.generateToken(authentication);
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim()).orElseThrow();
        CreditAccount account = creditAccountRepository.findByUserId(user.getId()).orElse(null);
        int credits = account != null ? account.getAvailableCredits() : 0;
        return buildAuthResponse(token, user, credits);
    }

    @Transactional(readOnly = true)
    public AuthResponse getCurrentUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidOperationException("User not found"));
        CreditAccount account = creditAccountRepository.findByUserId(user.getId()).orElse(null);
        int credits = account != null ? account.getAvailableCredits() : 0;
        // No new token on /me, return current user info
        return buildAuthResponse(null, user, credits);
    }

    private AuthResponse buildAuthResponse(String token, User user, int credits) {
        Set<String> roles = user.getRoles().stream()
                .map(Enum::name)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .headline(user.getHeadline())
                .avatarUrl(user.getAvatarUrl())
                .roles(roles)
                .availableCredits(credits)
                .build();
    }
}
