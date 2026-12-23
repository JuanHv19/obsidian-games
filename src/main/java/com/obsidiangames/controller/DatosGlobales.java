package com.obsidiangames.controller;

import com.obsidiangames.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import java.time.Year;

@ControllerAdvice(assignableTypes = {PaginaController.class, AdminController.class, AuthController.class, TiendaController.class})
public class DatosGlobales {
    private final CatalogoService catalogo;
    private final CarritoService carrito;
    private final UsuarioService usuarios;
    public DatosGlobales(CatalogoService catalogo, CarritoService carrito, UsuarioService usuarios) {
        this.catalogo = catalogo; this.carrito = carrito; this.usuarios = usuarios;
    }
    @ModelAttribute
    public void compartir(Model model, Authentication auth) {
        model.addAttribute("menuCategorias", catalogo.listarCategorias());
        carrito.detallar();
        model.addAttribute("carritoCantidad", carrito.cantidad());
        model.addAttribute("anio", Year.now().getValue());
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken))
            model.addAttribute("usuarioActual", usuarios.obtenerPorCorreo(auth.getName()));
    }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public String imagenGrande(org.springframework.web.servlet.mvc.support.RedirectAttributes flash) {
        flash.addFlashAttribute("error", "La portada es demasiado grande. Sube una imagen de hasta 3 MB.");
        return "redirect:/admin/productos";
    }
}
