package com.edu.chamados.users.dtos;
public record AuthResponse(String token, String tokenType, long expiresIn, UserResponse user) { }
