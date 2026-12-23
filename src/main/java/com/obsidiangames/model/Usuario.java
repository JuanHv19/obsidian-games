package com.obsidiangames.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "usuarios")
public class Usuario {
    public enum Rol { ADMIN, CLIENTE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(min = 2, max = 80)
    @Column(nullable = false, length = 80)
    private String nombre;

    @NotBlank @Email @Size(max = 120)
    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    @NotBlank
    @Column(nullable = false)
    private String clave;

    @NotNull @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Rol rol = Rol.CLIENTE;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }

}
