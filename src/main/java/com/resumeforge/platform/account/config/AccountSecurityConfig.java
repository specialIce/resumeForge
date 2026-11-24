package com.resumeforge.platform.account.config;

import com.resumeforge.platform.account.infrastructure.persistence.UserAccountJpaRepository;
import com.resumeforge.platform.account.security.AccountPrincipal;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import com.resumeforge.platform.account.security.AccountSecurityErrors;

import java.util.Locale;

@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class AccountSecurityConfig {

    @Bean
    public AuthenticationManager accountAuthenticationManager(
            UserAccountJpaRepository accountRepository,
            PasswordEncoder passwordEncoder
    ){
        UserDetailsService userDetailsService = email -> accountRepository
                .findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .map(AccountPrincipal::new)
                .orElseThrow(()->new UsernameNotFoundException("账号不存在"));

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain accountSecurityFilterChain(
            HttpSecurity http,
            AuthenticationManager accountAuthenticationManager
    ) throws Exception {
        AccountSecurityErrors errors = new AccountSecurityErrors();

        return http
                .securityMatcher("/api/v1/**")
                .authenticationManager(accountAuthenticationManager)
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(errors::authenticationRequired)
                        .accessDeniedHandler(errors::accessDenied)
                )
                .requestCache(cache -> cache.disable())
                .formLogin(login -> login
                        .loginProcessingUrl("/api/v1/auth/login")
                        .usernameParameter("email")
                        .successHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT))
                        .failureHandler(errors::loginFailed)
                )
                .logout(logout -> logout
                        .logoutUrl("/api/v1/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT))
                )
                .build();
    }
}
