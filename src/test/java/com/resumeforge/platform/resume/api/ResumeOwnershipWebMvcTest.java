package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.account.config.AccountPasswordConfig;
import com.resumeforge.platform.account.config.AccountSecurityConfig;
import com.resumeforge.platform.account.domain.UserAccount;
import com.resumeforge.platform.account.infrastructure.persistence.UserAccountJpaRepository;
import com.resumeforge.platform.account.security.AccountPrincipal;
import com.resumeforge.platform.resume.application.ResumeService;
import com.resumeforge.platform.resume.domain.Resume;
import com.resumeforge.platform.resume.infrastructure.persistence.ResumeJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ResumeController.class)
@Import({
        AccountSecurityConfig.class,
        AccountPasswordConfig.class,
        ResumeService.class
})
class ResumeOwnershipWebMvcTest {

    private static final long OWNER_ID = 101L;
    private static final long OTHER_ACCOUNT_ID = 202L;
    private static final String DETAIL_URL = "/api/v1/resumes/{publicId}";

    private final Resume resume = Resume.create(OWNER_ID, "账号 A 的简历");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ResumeJpaRepository resumeRepository;

    @MockitoBean
    private UserAccountJpaRepository accountRepository;

    @Test
    void anonymousRequestReturns401() throws Exception {
        mockMvc.perform(get(DETAIL_URL, resume.getPublicId()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(resumeRepository);
    }

    @Test
    void ownerCanReadOwnResume() throws Exception {
        when(resumeRepository.findByPublicIdAndOwnerIdAndDeletedAtIsNull(
                resume.getPublicId(), OWNER_ID
        )).thenReturn(Optional.of(resume));

        mockMvc.perform(get(DETAIL_URL, resume.getPublicId())
                        .with(signedInAs(OWNER_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("账号 A 的简历"));

        verify(resumeRepository).findByPublicIdAndOwnerIdAndDeletedAtIsNull(
                resume.getPublicId(), OWNER_ID
        );
    }

    @Test
    void anotherAccountGets404() throws Exception {
        when(resumeRepository.findByPublicIdAndOwnerIdAndDeletedAtIsNull(
                resume.getPublicId(), OTHER_ACCOUNT_ID
        )).thenReturn(Optional.empty());

        mockMvc.perform(get(DETAIL_URL, resume.getPublicId())
                        .with(signedInAs(OTHER_ACCOUNT_ID)))
                .andExpect(status().isNotFound());

        verify(resumeRepository).findByPublicIdAndOwnerIdAndDeletedAtIsNull(
                resume.getPublicId(), OTHER_ACCOUNT_ID
        );
    }

    private static RequestPostProcessor signedInAs(long accountId) {
        UserAccount account = mock(UserAccount.class);
        when(account.getId()).thenReturn(accountId);
        when(account.getEmail()).thenReturn("account-" + accountId + "@example.com");
        when(account.getPasswordHash()).thenReturn("test-only-hash");

        return user(new AccountPrincipal(account));
    }
}