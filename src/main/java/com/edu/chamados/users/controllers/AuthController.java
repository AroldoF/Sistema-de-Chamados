package com.edu.chamados.users.controllers;

import com.edu.chamados.shared.exceptions.BusinessRuleException;
import com.edu.chamados.shared.security.JwtService;
import com.edu.chamados.users.dtos.*;
import com.edu.chamados.users.entities.UserAccount;
import com.edu.chamados.users.entities.UserType;
import com.edu.chamados.users.repositories.UserRepository;
import com.edu.chamados.users.services.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;

@RestController @RequestMapping("/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager; private final UserRepository users; private final PasswordEncoder encoder;
    private final JwtService jwt; private final UserService userService; private final long expiration;
    public AuthController(AuthenticationManager authenticationManager, UserRepository users, PasswordEncoder encoder, JwtService jwt, UserService userService, @Value("${jwt.expiration-ms}") long expiration) {
        this.authenticationManager=authenticationManager; this.users=users; this.encoder=encoder; this.jwt=jwt; this.userService=userService; this.expiration=expiration;
    }
    @Operation(security = {})
    @PostMapping("/registrar") @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@RequestBody @Valid RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) throw new BusinessRuleException("O e-mail já está em uso.");
        if (users.existsByRegistration(request.registration())) throw new BusinessRuleException("A matrícula já está em uso.");
        UserAccount user=new UserAccount(); user.setName(request.name()); user.setEmail(request.email().toLowerCase()); user.setRegistration(request.registration());
        user.setPassword(encoder.encode(request.password())); user.setType(UserType.SOLICITANTE); user.setActive(true);
        return userService.toResponse(users.save(user));
    }
    @Operation(security = {})
    @PostMapping("/login") public AuthResponse login(@RequestBody @Valid AuthRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        UserAccount user=users.findByEmailIgnoreCase(request.email()).orElseThrow();
        return new AuthResponse(jwt.issue(user), "Bearer", expiration, userService.toResponse(user));
    }
}
