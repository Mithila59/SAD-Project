package com.example.threadtrace;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService users(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
            User.withUsername("admin").password(encoder.encode(
                System.getenv().getOrDefault("TT_ADMIN_PASSWORD", "ChangeMe_Admin_2026!"))).roles("ADMIN").build(),
            User.withUsername("brand-demo").password(encoder.encode(
                System.getenv().getOrDefault("TT_BRAND_PASSWORD", "ChangeMe_Brand_2026!"))).roles("BRAND").build(),
            User.withUsername("auditor").password(encoder.encode(
                System.getenv().getOrDefault("TT_AUDITOR_PASSWORD", "ChangeMe_Auditor_2026!"))).roles("AUDITOR").build()
        );
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/p/**", "/qr/**", "/api/health", "/error").permitAll()
                .requestMatchers("/api/**").hasAnyRole("ADMIN", "BRAND", "AUDITOR")
                .requestMatchers("/", "/admin/**").hasAnyRole("ADMIN", "AUDITOR")
                .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults())
            .formLogin(Customizer.withDefaults());
        return http.build();
    }
}
