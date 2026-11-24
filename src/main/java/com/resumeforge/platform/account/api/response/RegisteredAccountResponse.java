package com.resumeforge.platform.account.api.response;

import java.time.Instant;

public record RegisteredAccountResponse(
        Long id,
        String email,
        Instant createdAt
) {
}
