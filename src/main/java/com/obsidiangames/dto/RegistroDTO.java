package com.obsidiangames.dto;

import jakarta.validation.constraints.*;


public class RegistroDTO {
    @NotBlank(message = "Escribe tu nombre") @Size(min = 2, max = 80, message = "Usa entre 2 y 80 caracteres")
    private String nombre;

    @NotBlank(message = "Escribe tu correo") @Email(message = "Ingresa un correo válido") @Size(max = 120, message = "Máximo 120 caracteres")
    private String correo;

    @NotBlank(message = "Escribe una contraseña") @Size(min = 8, max = 60, message = "Usa entre 8 y 60 caracteres")
    private String clave;

    @NotBlank(message = "Repite tu contraseña") @Size(max = 60, message = "Máximo 60 caracteres")
    private String confirmarClave;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo == null ? null : correo.trim(); }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public String getConfirmarClave() { return confirmarClave; }
    public void setConfirmarClave(String confirmarClave) { this.confirmarClave = confirmarClave; }

    @AssertTrue(message = "Las contraseñas no coinciden")
    public boolean isClavesIguales() { return clave == null || clave.equals(confirmarClave); }
}
