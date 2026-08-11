package com.example.security;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                // Add favicon.ico and broad static resource paths
                .requestMatchers("/login", "/upload", "/error", "/favicon.ico", "/css/**", "/js/**", "/images/**", "/webjars/**", "/api/files/**").permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/home", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );
        return http.build();
    }

    // Password Encoder bean (BCrypt hashing)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // In-memory test users (Admin & User)
    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        UserDetails user = User.builder()
                .username("user")
                .password(encoder.encode("password123"))
                .roles("USER")
                .build();

        UserDetails admin = User.builder()
                .username("admin")
                .password(encoder.encode("admin123"))
                .roles("ADMIN", "USER")
                .build();

        UserDetails customer = User.builder()
                .username("customer")
                .password(encoder.encode("1234"))
                .roles("CUSTOMER")
                .build();

        return new InMemoryUserDetailsManager(user, admin, customer);
    }

    @Bean
    public CommandLineRunner PringEncryptedPasswords(PasswordEncoder encoder) {
        return args -> {
            System.out.println("==================================================");
            System.out.println("BCRYPT ENCRYPTED PASSWORDS IN CONSOLE:");
            System.out.println("user     ('password123') -> " + encoder.encode("password123"));
            System.out.println("admin    ('admin123')    -> " + encoder.encode("admin123"));
            System.out.println("customer ('1234')        -> " + encoder.encode("1234"));
            System.out.println("==================================================");
        };
    }
}