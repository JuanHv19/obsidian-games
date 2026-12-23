package com.obsidiangames.dto;

import jakarta.validation.constraints.*;


public class CategoriaDTO {
    @NotBlank(message = "Escribe el nombre de la categoría") @Size(min = 2, max = 60, message = "Usa entre 2 y 60 caracteres")
    private String nombre;

    @NotBlank(message = "Escribe una descripción") @Size(min = 5, max = 250, message = "Usa entre 5 y 250 caracteres")
    private String descripcion;

    @NotBlank(message = "Selecciona un color") @Pattern(regexp = "#[0-9a-fA-F]{6}", message = "El color debe tener formato hexadecimal")
    private String color = "#7c3aed";

    @NotBlank(message = "Selecciona un banner") @Pattern(regexp = "/img/banners/(accion|aventura|terror|deportes|estrategia|rpg)\\.svg", message = "Selecciona uno de los banners disponibles")
    private String banner = "/img/banners/accion.svg";

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion == null ? null : descripcion.trim(); }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getBanner() { return banner; }
    public void setBanner(String banner) { this.banner = banner; }

}
