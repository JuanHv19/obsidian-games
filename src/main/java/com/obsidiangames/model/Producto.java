package com.obsidiangames.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
@Table(name = "productos")
public class Producto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(min = 2, max = 100)
    @Column(nullable = false, length = 100)
    private String nombre;

    @NotBlank @Size(min = 10, max = 1200)
    @Column(nullable = false, length = 1200)
    private String descripcion;

    @NotBlank @Size(max = 80)
    @Column(nullable = false, length = 80)
    private String plataforma;

    @NotNull @DecimalMin("0.01") @DecimalMax("99999.99") @Digits(integer = 5, fraction = 2)
    @Column(nullable = false, precision = 7, scale = 2)
    private BigDecimal precio;

    @DecimalMin("0.01") @DecimalMax("99999.99") @Digits(integer = 5, fraction = 2)
    @Column(precision = 7, scale = 2)
    private BigDecimal precioAnterior;

    @NotNull @DecimalMin("0.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1)
    @Column(nullable = false, precision = 2, scale = 1)
    private BigDecimal valoracion = new BigDecimal("0.0");

    @NotNull @Min(0) @Max(99999)
    @Column(nullable = false)
    private Integer stock = 0;

    @NotBlank @Size(max = 255)
    @Column(nullable = false)
    private String imagen = "/img/covers/sin-portada.svg";

    @Column(nullable = false)
    private boolean activo = true;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getPlataforma() { return plataforma; }
    public void setPlataforma(String plataforma) { this.plataforma = plataforma; }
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
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public boolean isOferta() { return precioAnterior != null && precioAnterior.compareTo(precio) > 0; }
}
