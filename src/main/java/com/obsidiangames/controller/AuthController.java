package com.obsidiangames.controller;

import com.obsidiangames.dto.RegistroDTO;
import com.obsidiangames.service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;

@Controller
public class AuthController {
    private final UsuarioService usuarios;
    public AuthController(UsuarioService usuarios) { this.usuarios = usuarios; }
    @GetMapping("/login") public String login() { return "auth/login"; }
    @GetMapping("/registro")
    public String registro(Model model) { model.addAttribute("registro", new RegistroDTO()); return "auth/registro"; }
    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registro") RegistroDTO datos, BindingResult result) {
        if (!result.hasErrors()) {
            try { usuarios.registrar(datos); return "redirect:/login?registro"; }
            catch (IllegalArgumentException ex) { result.rejectValue("correo", "duplicado", ex.getMessage()); }
            catch (DataIntegrityViolationException ex) { result.rejectValue("correo", "duplicado", "El correo ya está registrado"); }
        }
        datos.setClave(""); datos.setConfirmarClave("");
        return "auth/registro";
    }
}
