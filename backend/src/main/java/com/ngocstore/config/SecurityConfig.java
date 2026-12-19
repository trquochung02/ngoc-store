package com.ngocstore.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                // Auth APIs
                .requestMatchers("/api/auth/**").permitAll()
                // Public catalog, saler list, and category browsing
                .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/categories/**").permitAll()
                // Order checkout and tracking for Guests
                .requestMatchers(HttpMethod.POST, "/api/orders/checkout").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/orders/code/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/orders/status/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/orders/track").permitAll()
                // Payment config + webhook (verified via API Key inside PaymentController) + simulate (gated by config)
                .requestMatchers(HttpMethod.GET, "/api/payment/config").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/payment/webhook").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/payment/simulate").permitAll()
                // Public read-only access to uploaded images/videos
                .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()
                // Authenticated file uploads strictly for SALER & ADMIN
                .requestMatchers(HttpMethod.POST, "/api/files/**").hasAnyRole("SALER", "ADMIN")
                // Saler area
                .requestMatchers("/api/saler/**").hasAnyRole("SALER", "ADMIN")
                // Admin area
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // Any other request requires authentication
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
