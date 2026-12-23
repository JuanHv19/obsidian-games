package com.obsidiangames.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginDTO(
        @NotBlank(message = "Escribe tu correo")
        @Email(message = "Ingresa un correo válido")
        @Size(max = 120, message = "Máximo 120 caracteres") String correo,
        @NotBlank(message = "Escribe tu contraseña")
        @Size(max = 60, message = "Máximo 60 caracteres") String clave) {
}
