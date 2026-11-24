package com.resumeforge.platform.account.application;

import com.resumeforge.platform.account.domain.UserAccount;
import com.resumeforge.platform.account.infrastructure.persistence.UserAccountJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountRegistrationService {
    private static final String DUPLICATE_EMAIL = "该邮箱已注册";

    private final UserAccountJpaRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountRegistrationService(
            UserAccountJpaRepository accountRepository,
            PasswordEncoder passwordEncoder
    ){
        this.accountRepository=accountRepository;
        this.passwordEncoder=passwordEncoder;
    }

    public UserAccount register(String email, String password){
        if (accountRepository.findByEmail(email).isPresent()){
            throw new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_EMAIL);
        }

        String passwordHash = passwordEncoder.encode(password);
        UserAccount account = UserAccount.create(email, passwordHash);

        try {
            return accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            if (accountRepository.findByEmail(email).isPresent()){
                throw new ResponseStatusException(HttpStatus.CONFLICT, DUPLICATE_EMAIL);
            }
            throw exception;
        }
    }
}
