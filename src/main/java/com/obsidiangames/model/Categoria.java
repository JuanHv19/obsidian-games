package com.obsidiangames.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categorias")
public class Categoria {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(min = 2, max = 60)
    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    @NotBlank @Size(min = 5, max = 250)
    @Column(nullable = false, length = 250)
    private String descripcion;

    @NotBlank @Pattern(regexp = "#[0-9a-fA-F]{6}")
    @Column(nullable = false, length = 7)
    private String color = "#7c3aed";

    @NotBlank @Pattern(regexp = "/img/banners/(accion|aventura|terror|deportes|estrategia|rpg)\\.svg")
    @Column(nullable = false)
    private String banner = "/img/banners/accion.svg";

    @OneToMany(mappedBy = "categoria")
    private List<Producto> productos = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getBanner() { return banner; }
    public void setBanner(String banner) { this.banner = banner; }
    public List<Producto> getProductos() { return productos; }
    public void setProductos(List<Producto> productos) { this.productos = productos; }

}
