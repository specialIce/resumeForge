package com.resumeforge.platform.account.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
public class AccountPasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder(){
        String id = "pbkdf2-sha256-v1";

        PasswordEncoder pbkdf2 = new Pbkdf2PasswordEncoder(
                "",
                16,
                600_000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256
        );

        return new DelegatingPasswordEncoder(
                id,
                Map.of(id,pbkdf2)
        );
    }
}
