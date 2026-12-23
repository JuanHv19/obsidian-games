package com.obsidiangames.service;

import com.obsidiangames.model.*;
import com.obsidiangames.dto.*;
import com.obsidiangames.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.nio.file.*;
import java.io.IOException;

@Service
@Transactional
public class CatalogoService {
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final DetallePedidoRepository detalles;
    private final Path directorio;

    public CatalogoService(CategoriaRepository categorias, ProductoRepository productos,
                           DetallePedidoRepository detalles, @Value("${app.upload-dir}") String directorio) {
        this.categorias = categorias;
        this.productos = productos;
        this.detalles = detalles;
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarCategorias() { return categorias.findAll(Sort.by("id")); }
    @Transactional(readOnly = true)
    public Categoria obtenerCategoria(Long id) {
        return categorias.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada"));
    }
    public Categoria guardarCategoria(Long id, CategoriaDTO datos) {
        String nombre = datos.getNombre().trim();
        if (categorias.existsByNombreIgnoreCaseAndIdNot(nombre, id == null ? 0L : id))
            throw new IllegalArgumentException("Ya existe una categoría con ese nombre");
        Categoria c = id == null ? new Categoria() : obtenerCategoria(id);
        c.setNombre(nombre); c.setDescripcion(datos.getDescripcion().trim());
        c.setColor(datos.getColor()); c.setBanner(datos.getBanner());
        return categorias.save(c);
    }
    public void eliminarCategoria(Long id) {
        Categoria c = obtenerCategoria(id);
        if (productos.existsByCategoriaId(id))
            throw new IllegalArgumentException("Esta categoría tiene juegos. Muévelos a otra categoría antes de eliminarla.");
        categorias.delete(c);
    }

    @Transactional(readOnly = true)
    public List<Producto> listarProductos() { return productos.findAll(Sort.by(Sort.Direction.DESC, "id")); }
    @Transactional(readOnly = true)
    public List<Producto> buscarProductos(Long categoria, String q) { return productos.buscar(categoria, q == null ? "" : q.trim()); }
    @Transactional(readOnly = true)
    public Producto obtenerProducto(Long id) {
        return productos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Juego no encontrado"));
    }
    public Producto guardarProducto(Long id, ProductoDTO datos) {
        Producto p = id == null ? new Producto() : productos.bloquearPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Juego no encontrado"));
        Categoria c = categorias.findById(datos.getCategoriaId())
                .orElseThrow(() -> new IllegalArgumentException("La categoría seleccionada ya no existe"));
        if (!datos.isOfertaValida()) throw new IllegalArgumentException("El precio anterior debe ser mayor que el precio actual");
        p.setNombre(datos.getNombre().trim()); p.setDescripcion(datos.getDescripcion().trim());
        p.setPlataforma(datos.getPlataforma().trim()); p.setPrecio(datos.getPrecio());
        p.setPrecioAnterior(datos.getPrecioAnterior()); p.setValoracion(datos.getValoracion());
        p.setStock(datos.getStock()); p.setImagen(datos.getImagen()); p.setActivo(datos.getActivo()); p.setCategoria(c);
        return productos.save(p);
    }
    public void eliminarProducto(Long id) {
        Producto p = productos.bloquearPorId(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        detalles.desvincularProducto(id);
        productos.delete(p);
    }

    public String guardarPortada(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;
        if (archivo.getSize() > 3 * 1024 * 1024) throw new IllegalArgumentException("La portada debe pesar como máximo 3 MB");
        try {
            byte[] b = archivo.getBytes();
            String extension;
            if (b.length >= 8 && b[0] == (byte)137 && b[1] == 80 && b[2] == 78 && b[3] == 71) extension = ".png";
            else if (b.length >= 3 && b[0] == (byte)255 && b[1] == (byte)216 && b[2] == (byte)255) extension = ".jpg";
            else if (b.length >= 12 && new String(b, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF") && new String(b, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP")) extension = ".webp";
            else throw new IllegalArgumentException("Sube una imagen JPG, PNG o WEBP válida");
            Files.createDirectories(directorio);
            String nombre = UUID.randomUUID() + extension;
            Files.write(directorio.resolve(nombre), b, StandardOpenOption.CREATE_NEW);
            return "/uploads/" + nombre;
        } catch (IOException e) { throw new IllegalArgumentException("No se pudo guardar la portada. Revisa el directorio de imágenes."); }
    }

}
