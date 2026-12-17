package com.edu.chamados.shared.security;

import com.edu.chamados.shared.web.ApiError;
import com.edu.chamados.users.entities.UserAccount;
import com.edu.chamados.users.repositories.UserRepository;
import tools.jackson.databind.json.JsonMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import java.time.LocalDateTime;

@Configuration @EnableWebSecurity @EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService userDetailsService(UserRepository repository) {
        return email -> repository.findByEmailIgnoreCase(email).filter(UserAccount::isActive)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado."));
    }
    @Bean DaoAuthenticationProvider authenticationProvider(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users); provider.setPasswordEncoder(encoder); return provider;
    }
    @Bean AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception { return configuration.getAuthenticationManager(); }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwt, JsonMapper mapper, DaoAuthenticationProvider provider) throws Exception {
        http.csrf(csrf -> csrf.disable()).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/auth/**", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/setores/**", "/categorias/**").hasAnyRole("ADMIN", "TECNICO", "SOLICITANTE")
                .requestMatchers("/setores/**", "/categorias/**").hasRole("ADMIN")
                .requestMatchers("/usuarios/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/chamados").hasRole("SOLICITANTE")
                .requestMatchers(HttpMethod.GET, "/chamados/**").hasAnyRole("ADMIN", "TECNICO", "SOLICITANTE")
                .requestMatchers("/chamados/*/assumir", "/chamados/*/resolver").hasRole("TECNICO")
                .requestMatchers("/chamados/*/interacoes").hasAnyRole("TECNICO", "SOLICITANTE")
                .requestMatchers("/chamados/*/cancelar").hasRole("SOLICITANTE")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> writeError(mapper, res, HttpStatus.UNAUTHORIZED, "Autenticação necessária."))
                .accessDeniedHandler((req, res, ex) -> writeError(mapper, res, HttpStatus.FORBIDDEN, "Acesso negado.")))
            .authenticationProvider(provider).addFilterBefore(jwt, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
    private static void writeError(JsonMapper mapper, HttpServletResponse response, HttpStatus status, String message) throws java.io.IOException {
        response.setStatus(status.value()); response.setContentType("application/json");
        mapper.writeValue(response.getOutputStream(), new ApiError(LocalDateTime.now(), status.value(), message, ""));
    }
    @Bean ApplicationRunner seedAdmin(UserRepository repository, PasswordEncoder encoder) {
        return args -> { if (!repository.existsByEmailIgnoreCase("admin@ifrn.edu.br")) {
            UserAccount admin = new UserAccount(); admin.setName("Administrador"); admin.setEmail("admin@ifrn.edu.br"); admin.setRegistration("ADMIN001"); admin.setType(com.edu.chamados.users.entities.UserType.ADMIN); admin.setPassword(encoder.encode("Admin@123")); admin.setActive(true); repository.save(admin);
        }};
    }
    @Bean ApplicationRunner seedDemoPasswords(UserRepository repository, PasswordEncoder encoder) {
        return args -> {
            setPasswordIfMissing(repository, encoder, "ana@ifrn.edu.br", "Solicita@123");
            setPasswordIfMissing(repository, encoder, "carla@ifrn.edu.br", "Tecnica@123");
        };
    }
    private static void setPasswordIfMissing(UserRepository repository, PasswordEncoder encoder, String email, String rawPassword) {
        repository.findByEmailIgnoreCase(email).ifPresent(user -> {
            user.setPassword(encoder.encode(rawPassword));
            repository.save(user);
        });
    }
}
