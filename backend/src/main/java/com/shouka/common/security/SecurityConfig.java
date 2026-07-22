package com.shouka.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.shouka.enterprise.security.EnterpriseApiAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final EnterpriseApiAuthenticationFilter enterpriseApiAuthenticationFilter;

    public SecurityConfig(
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            EnterpriseApiAuthenticationFilter enterpriseApiAuthenticationFilter) {
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.enterpriseApiAuthenticationFilter = enterpriseApiAuthenticationFilter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/api/v1/public/**",
                                "/api/v1/auth/sms/register",
                                "/api/v1/auth/register",
                                "/api/v1/auth/enterprise/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh",
                                "/api/v1/cards/**",
                                "/api/v1/quotes/**",
                                "/actuator/health",
                                "/actuator/info",
                                "/v3/api-docs/**",
                                "/swagger-ui.html",
                                "/swagger-ui/**")
                        .permitAll()
                        .requestMatchers("/api/v1/open/enterprise/**")
                        .permitAll()
                        .requestMatchers("/api/v1/enterprise/**")
                        .hasAnyRole("ENTERPRISE_ADMIN", "ENTERPRISE_MEMBER")
                        .requestMatchers("/api/v1/users/**")
                        .hasRole("USER")
                        .requestMatchers(
                                "/api/v1/admin/settlements/**",
                                "/api/v1/admin/reconciliations/**")
                        .hasAnyRole("PLATFORM_ADMIN", "FINANCE_ADMIN")
                        .requestMatchers(
                                "/api/v1/admin/risk-reviews/**",
                                "/api/v1/admin/verification-tasks/**")
                        .hasAnyRole("PLATFORM_ADMIN", "RISK_AUDITOR")
                        .requestMatchers("/api/v1/admin/tickets/**")
                        .hasAnyRole("PLATFORM_ADMIN", "CUSTOMER_SERVICE")
                        .requestMatchers("/api/v1/admin/**")
                        .hasRole("PLATFORM_ADMIN")
                        .anyRequest()
                        .authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(enterpriseApiAuthenticationFilter, JwtAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
