package com.obsidiangames.controller;

import com.obsidiangames.service.*;
import com.obsidiangames.dto.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final CatalogoService catalogo;
    private final PedidoService pedidos;

    public AdminController(CatalogoService catalogo, PedidoService pedidos) {
        this.catalogo = catalogo;
        this.pedidos = pedidos;
    }

    @GetMapping
    public String panel(Model model) {
        var lista = catalogo.listarProductos();
        model.addAttribute("totalProductos", lista.size()); model.addAttribute("totalCategorias", catalogo.listarCategorias().size());
        model.addAttribute("totalPedidos", pedidos.listar().size()); model.addAttribute("sinStock", lista.stream().filter(p -> p.getStock() == 0).count());
        model.addAttribute("ultimos", pedidos.listar().stream().limit(5).toList()); return "admin/index";
    }
    @GetMapping("/pedidos")
    public String pedidos(Model model) { model.addAttribute("pedidos", pedidos.listar()); model.addAttribute("esAdmin", true); return "pedidos/lista"; }

    private void completar(Model model, Long id, ProductoDTO dto) {
        model.addAttribute("id", id); model.addAttribute("categorias", catalogo.listarCategorias());
        model.addAttribute("portadas", List.of("sin-portada.svg", "helldivers2.jpg", "forzaHorizon5.jpg", "demonsSouls.jpg", "stardewValley.jpg", "hogwartsLegacy.jpg", "phasmophobia.jpg", "residentEvil7.jpg", "NBA2K27.jpg", "EASPORTSFC26.jpg", "ageEmpiresIV.jpg", "civilizationVI.jpg", "baldursGate3.jpg", "theWitcher3.jpg", "diablo4.jpg"));
    }

    @GetMapping("/categorias") public String listaCategoria(Model model) { model.addAttribute("categorias", catalogo.listarCategorias()); return "admin/categorias/lista"; }
    @GetMapping("/categorias/nuevo")
    public String nuevoCategoria(Model model) { model.addAttribute("categoria", new CategoriaDTO()); model.addAttribute("id", null); return "admin/categorias/form"; }
    @GetMapping("/categorias/{id}/editar")
    public String editarCategoria(@PathVariable Long id, Model model) {
        var c = catalogo.obtenerCategoria(id); var dto = new CategoriaDTO();
        dto.setNombre(c.getNombre()); dto.setDescripcion(c.getDescripcion()); dto.setColor(c.getColor()); dto.setBanner(c.getBanner());
        model.addAttribute("categoria", dto); model.addAttribute("id", id); return "admin/categorias/form";
    }
    @PostMapping({"/categorias/guardar", "/categorias/{id}/guardar"})
    public String guardarCategoria(@PathVariable(required = false) Long id, @Valid @ModelAttribute("categoria") CategoriaDTO datos,
                          BindingResult result, Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try { catalogo.guardarCategoria(id, datos); flash.addFlashAttribute("exito", "Categoría guardada correctamente"); return "redirect:/admin/categorias"; }
            catch (IllegalArgumentException ex) { result.reject("categoria", ex.getMessage()); }
            catch (DataIntegrityViolationException ex) { result.reject("categoria", "Ya existe una categoría con ese nombre"); }
        }
        model.addAttribute("id", id); return "admin/categorias/form";
    }
    @PostMapping("/categorias/{id}/eliminar")
    public String eliminarCategoria(@PathVariable Long id, RedirectAttributes flash) {
        try { catalogo.eliminarCategoria(id); flash.addFlashAttribute("exito", "Categoría eliminada"); }
        catch (IllegalArgumentException ex) { flash.addFlashAttribute("error", ex.getMessage()); }
        catch (DataIntegrityViolationException ex) { flash.addFlashAttribute("error", "Hay juegos asociados a esta categoría"); }
        return "redirect:/admin/categorias";
    }

    @GetMapping("/productos") public String listaProducto(Model model) { model.addAttribute("productos", catalogo.listarProductos()); return "admin/productos/lista"; }
    @GetMapping("/productos/nuevo")
    public String nuevoProducto(Model model) { ProductoDTO dto = new ProductoDTO(); model.addAttribute("producto", dto); completar(model, null, dto); return "admin/productos/form"; }
    @GetMapping("/productos/{id}/editar")
    public String editarProducto(@PathVariable Long id, Model model) {
        var p = catalogo.obtenerProducto(id); var d = new ProductoDTO();
        d.setNombre(p.getNombre()); d.setDescripcion(p.getDescripcion());
        d.setPlataforma(p.getPlataforma()); d.setPrecio(p.getPrecio()); d.setPrecioAnterior(p.getPrecioAnterior());
        d.setValoracion(p.getValoracion()); d.setStock(p.getStock()); d.setImagen(p.getImagen());
        d.setActivo(p.getActivo()); d.setCategoriaId(p.getCategoria().getId());
        model.addAttribute("producto", d); completar(model, id, d); return "admin/productos/form";
    }
    @PostMapping({"/productos/guardar", "/productos/{id}/guardar"})
    public String guardarProducto(@PathVariable(required = false) Long id, @Valid @ModelAttribute("producto") ProductoDTO datos,
                          BindingResult result, @RequestParam(required = false) MultipartFile portada,
                          Model model, RedirectAttributes flash) {
        if (!result.hasErrors()) {
            try {
                String imagen = catalogo.guardarPortada(portada); if (imagen != null) datos.setImagen(imagen);
                catalogo.guardarProducto(id, datos); flash.addFlashAttribute("exito", "Juego guardado. El catálogo ya refleja el cambio.");
                return "redirect:/admin/productos";
            } catch (IllegalArgumentException ex) { result.reject("producto", ex.getMessage()); }
        }
        completar(model, id, datos); return "admin/productos/form";
    }
    @PostMapping("/productos/{id}/eliminar")
    public String eliminarProducto(@PathVariable Long id, RedirectAttributes flash) {
        catalogo.eliminarProducto(id); flash.addFlashAttribute("exito", "Juego eliminado del catálogo. Los recibos anteriores se conservan.");
        return "redirect:/admin/productos";
    }

}
