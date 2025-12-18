package com.loanease.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableWebSecurity
public class DatabaseConfig implements WebMvcConfigurer {

    // ========== PASSWORD ENCODER ==========
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ========== SECURITY CONFIGURATION ==========
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Admin-only pages
                .requestMatchers("/admin/**").hasRole("ADMIN")
                
                // Public pages
                .requestMatchers(
                    "/", "/intro", "/login", "/register",
                    "/css/**", "/js/**", "/images/**", "/static/**",
                    "/error", "/favicon.ico"
                ).permitAll()
                
                // Authenticated pages for both USER and ADMIN
                .requestMatchers(
                    "/dashboard", "/loan-request", "/loan-apply",
                    "/loans", "/profile", "/profile/update",
                    "/payment", "/logout"
                ).authenticated()
                
                // All other requests require authentication
                .anyRequest().authenticated()
            )
            
            // ========== LOGIN CONFIGURATION ==========
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/login?error=true")
                .usernameParameter("username")
                .passwordParameter("password")
                .permitAll()
            )
            
            // ========== LOGOUT CONFIGURATION ==========
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            
            // ========== SESSION MANAGEMENT ==========
            .sessionManagement(session -> session
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            )
            
            // ========== CSRF CONFIGURATION ==========
            .csrf(csrf -> csrf
                .ignoringRequestMatchers(
                    "/login", "/register", "/logout",
                    "/loan-apply", "/profile/update", "/payment"
                )
            )
            
            // ========== EXCEPTION HANDLING ==========
            .exceptionHandling(exception -> exception
                .accessDeniedPage("/error")
            );

        return http.build();
    }

    // ========== STATIC RESOURCES CONFIGURATION ==========
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**").addResourceLocations("classpath:/static/").setCachePeriod(3600);
        registry.addResourceHandler("/css/**").addResourceLocations("classpath:/static/css/").setCachePeriod(3600);
        registry.addResourceHandler("/js/**").addResourceLocations("classpath:/static/js/").setCachePeriod(3600);
        registry.addResourceHandler("/images/**").addResourceLocations("classpath:/static/images/").setCachePeriod(3600);
        registry.addResourceHandler("/fonts/**").addResourceLocations("classpath:/static/fonts/").setCachePeriod(3600);
        registry.addResourceHandler("/favicon.ico").addResourceLocations("classpath:/static/");
    }
}
