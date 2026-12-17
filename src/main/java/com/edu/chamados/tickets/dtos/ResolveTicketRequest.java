package com.edu.chamados.tickets.dtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record ResolveTicketRequest(@NotBlank @Size(max = 10000) String solution) { }
