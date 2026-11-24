package com.resumeforge.platform.account.security;

import com.resumeforge.platform.account.domain.UserAccount;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public final class AccountPrincipal extends User {
    private final Long accountId;

    public AccountPrincipal(UserAccount account){
        super(
                account.getEmail(),
                account.getPasswordHash(),
                AuthorityUtils.createAuthorityList("ROLE_USER")
        );

        this.accountId = account.getId();
    }

    public Long getAccountId() {
        return accountId;
    }
}
