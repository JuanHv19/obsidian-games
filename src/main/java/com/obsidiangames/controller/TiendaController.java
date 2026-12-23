package com.obsidiangames.controller;

import com.obsidiangames.dto.CompraDTO;
import com.obsidiangames.service.*;
import com.obsidiangames.model.Pedido;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.security.core.Authentication;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class TiendaController {
    private final CarritoService carrito;
    private final PedidoService pedidos;

    public TiendaController(CarritoService carrito, PedidoService pedidos) {
        this.carrito = carrito;
        this.pedidos = pedidos;
    }

    private void completarCarrito(Model model) {
        model.addAttribute("lineas", carrito.detallar());
        model.addAttribute("subtotal", carrito.subtotal());
        model.addAttribute("cantidad", carrito.cantidad());
    }

    @GetMapping({"/carrito", "/carrito.html"})
    public String ver(Model model) { completarCarrito(model); return "carrito"; }
    @PostMapping("/carrito/agregar")
    public String agregar(@RequestParam Long productoId, @RequestParam(defaultValue = "1") int cantidad, RedirectAttributes flash) {
        try { carrito.agregar(productoId, cantidad); flash.addFlashAttribute("exito", "Juego agregado al carrito"); }
        catch (IllegalArgumentException ex) { flash.addFlashAttribute("error", ex.getMessage()); }
        catch (org.springframework.web.server.ResponseStatusException ex) { flash.addFlashAttribute("error", "Este juego ya no está disponible"); }
        return "redirect:/carrito";
    }
    @PostMapping("/carrito/cantidad")
    public String cambiar(@RequestParam Long productoId, @RequestParam int cantidad, RedirectAttributes flash) {
        try { carrito.cambiar(productoId, cantidad); }
        catch (IllegalArgumentException ex) { flash.addFlashAttribute("error", ex.getMessage()); }
        catch (org.springframework.web.server.ResponseStatusException ex) { carrito.quitar(productoId); flash.addFlashAttribute("error", "El juego fue retirado del catálogo"); }
        return "redirect:/carrito";
    }
    @PostMapping("/carrito/quitar")
    public String quitar(@RequestParam Long productoId) { carrito.quitar(productoId); return "redirect:/carrito"; }
    @PostMapping("/carrito/vaciar") public String vaciar() { carrito.vaciar(); return "redirect:/carrito"; }

    @GetMapping("/compra")
    public String formulario(Model model, RedirectAttributes flash) {
        if (carrito.detallar().isEmpty()) { flash.addFlashAttribute("error", "Agrega un juego antes de comprar"); return "redirect:/carrito"; }
        CompraDTO compra = new CompraDTO(); compra.setToken(carrito.token()); compra.setMetodoPago("credito");
        model.addAttribute("compra", compra); completar(model, compra); return "compra";
    }
    private void completar(Model model, CompraDTO compra) {
        completarCarrito(model);
        model.addAttribute("envio", pedidos.calcularEnvio(carrito.subtotal(), compra.getZona()));
    }
    @PostMapping("/compra")
    public String comprar(@Valid @ModelAttribute("compra") CompraDTO datos, BindingResult result,
                          Authentication auth, HttpSession session, Model model) {
        synchronized (session) {
            var previo = pedidos.buscarPorToken(datos.getToken(), auth.getName());
            if (previo.isPresent()) return "redirect:/pedidos/" + previo.get().getId();
            if (!carrito.tokenValido(datos.getToken())) result.reject("token", "El carrito cambió. Vuelve a abrir la página de compra.");
            if (!result.hasErrors()) {
                try {
                    Pedido pedido = pedidos.comprar(auth.getName(), datos, carrito.copiar());
                    carrito.vaciar(); return "redirect:/pedidos/" + pedido.getId();
                } catch (IllegalArgumentException ex) { result.reject("compra", ex.getMessage()); }
            }
            datos.limpiarDatosTemporales(); completar(model, datos); return "compra";
        }
    }
    @GetMapping("/mis-pedidos")
    public String historial(Authentication auth, Model model) {
        model.addAttribute("pedidos", pedidos.misPedidos(auth.getName())); model.addAttribute("esAdmin", false); return "pedidos/lista";
    }
    @GetMapping("/pedidos/{id}")
    public String recibo(@PathVariable Long id, Authentication auth, Model model) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("pedido", pedidos.obtenerParaUsuario(id, auth.getName(), admin));
        model.addAttribute("esAdmin", admin); return "pedidos/recibo";
    }

}
