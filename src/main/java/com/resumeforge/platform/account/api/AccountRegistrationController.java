package com.resumeforge.platform.account.api;

import com.resumeforge.platform.account.api.request.RegisterAccountRequest;
import com.resumeforge.platform.account.api.response.RegisteredAccountResponse;
import com.resumeforge.platform.account.application.AccountRegistrationService;
import com.resumeforge.platform.account.domain.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AccountRegistrationController {
    private final AccountRegistrationService registrationService;

    public AccountRegistrationController(AccountRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisteredAccountResponse register(
            @Valid @RequestBody RegisterAccountRequest request
    ){
        UserAccount account = registrationService.register(
                request.email(), request.password()
        );

        return new RegisteredAccountResponse(
                account.getId(), account.getEmail(), account.getCreatedAt()
        );
    }
}
