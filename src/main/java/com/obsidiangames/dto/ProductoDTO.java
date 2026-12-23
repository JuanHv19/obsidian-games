package com.obsidiangames.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;


public class ProductoDTO {
    @NotBlank(message = "Escribe el nombre del juego") @Size(min = 2, max = 100, message = "Usa entre 2 y 100 caracteres")
    private String nombre;

    @NotBlank(message = "Escribe la descripción") @Size(min = 10, max = 1200, message = "Usa entre 10 y 1200 caracteres")
    private String descripcion;

    @NotBlank(message = "Escribe la plataforma") @Size(max = 80, message = "Máximo 80 caracteres")
    private String plataforma;

    @NotNull(message = "Ingresa el precio") @DecimalMin(value = "0.01", message = "El precio debe ser mayor a cero") @DecimalMax(value = "99999.99", message = "Máximo S/ 99999.99") @Digits(integer = 5, fraction = 2, message = "Usa como máximo 2 decimales")
    private BigDecimal precio;

    @DecimalMin(value = "0.01", message = "El precio anterior debe ser mayor a cero") @DecimalMax(value = "99999.99", message = "Máximo S/ 99999.99") @Digits(integer = 5, fraction = 2, message = "Usa como máximo 2 decimales")
    private BigDecimal precioAnterior;

    @NotNull(message = "Ingresa la valoración") @DecimalMin(value = "0.0", message = "La valoración mínima es 0") @DecimalMax(value = "5.0", message = "La valoración máxima es 5") @Digits(integer = 1, fraction = 1, message = "Usa como máximo 1 decimal")
    private BigDecimal valoracion = new BigDecimal("0.0");

    @NotNull(message = "Ingresa el stock") @Min(value = 0, message = "El stock no puede ser negativo") @Max(value = 99999, message = "Máximo 99999 unidades")
    private Integer stock = 0;

    @NotBlank(message = "Selecciona una portada") @Size(max = 255) @Pattern(regexp = "/(img/covers|uploads)/[A-Za-z0-9._-]+", message = "Usa una portada disponible o carga una imagen")
    private String imagen = "/img/covers/sin-portada.svg";

    
    private boolean activo = true;

    @NotNull(message = "Selecciona una categoría") @Positive(message = "Selecciona una categoría válida")
    private Long categoriaId;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre == null ? null : nombre.trim(); }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion == null ? null : descripcion.trim(); }
    public String getPlataforma() { return plataforma; }
    public void setPlataforma(String plataforma) { this.plataforma = plataforma == null ? null : plataforma.trim(); }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public BigDecimal getPrecioAnterior() { return precioAnterior; }
    public void setPrecioAnterior(BigDecimal precioAnterior) { this.precioAnterior = precioAnterior; }
    public BigDecimal getValoracion() { return valoracion; }
    public void setValoracion(BigDecimal valoracion) { this.valoracion = valoracion; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }
    public boolean getActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }

    @AssertTrue(message = "El precio anterior debe ser mayor que el precio actual")
    public boolean isOfertaValida() { return precioAnterior == null || precio == null || precioAnterior.compareTo(precio) > 0; }
}
