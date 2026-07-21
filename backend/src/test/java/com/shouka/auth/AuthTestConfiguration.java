package com.shouka.auth;

import com.shouka.auth.service.AuthStateStore;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class AuthTestConfiguration {

    @Bean
    @Primary
    AuthStateStore testAuthStateStore() {
        return new InMemoryAuthStateStore();
    }
}
