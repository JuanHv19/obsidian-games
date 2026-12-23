package com.obsidiangames.controller;

import com.obsidiangames.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@Controller
public class PaginaController {
    private final CatalogoService catalogo;
    public PaginaController(CatalogoService catalogo) { this.catalogo = catalogo; }
    @GetMapping({"/", "/index.html"})
    public String inicio(Model model) {
        model.addAttribute("totalProductos", catalogo.buscarProductos(null, "").size());
        model.addAttribute("destacados", catalogo.buscarProductos(null, "").stream().limit(8).toList());
        return "index";
    }
    @GetMapping({"/catalogo", "/catalogo.html"})
    public String catalogo(@RequestParam(required = false) Long categoria, @RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("productos", catalogo.buscarProductos(categoria, q));
        model.addAttribute("categoriaSeleccionada", categoria); model.addAttribute("q", q);
        return "catalogo";
    }
    @GetMapping({"/ofertas", "/ofertas.html"})
    public String ofertas(Model model) {
        model.addAttribute("productos", catalogo.buscarProductos(null, "").stream().filter(p -> p.isOferta()).toList());
        return "ofertas";
    }
    @GetMapping({"/nosotros", "/nosotros.html"})
    public String nosotros(Model model) {
        model.addAttribute("totalProductos", catalogo.buscarProductos(null, "").size());
        model.addAttribute("totalCategorias", catalogo.listarCategorias().size()); return "nosotros";
    }
    @GetMapping({"/servicios", "/servicios.html"}) public String servicios() { return "servicios"; }
    @GetMapping({"/proveedores", "/proveedores.html"}) public String proveedores() { return "proveedores"; }
    @GetMapping({"/cultura", "/cultura.html"}) public String cultura() { return "cultura"; }
    @GetMapping({"/faq", "/faq.html"}) public String faq() { return "faq"; }
    @GetMapping("/cuenta")
    public String cuenta(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")) ? "redirect:/admin" : "redirect:/catalogo";
    }
}
