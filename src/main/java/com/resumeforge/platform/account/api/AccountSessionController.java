package com.resumeforge.platform.account.api;

import com.resumeforge.platform.account.security.AccountPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AccountSessionController {

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/me")
    public CurrentAccountResponse me(@AuthenticationPrincipal AccountPrincipal account) {
        return new CurrentAccountResponse(account.getAccountId(), account.getUsername());
    }

    public record CurrentAccountResponse(Long id, String email) {
    }
}
