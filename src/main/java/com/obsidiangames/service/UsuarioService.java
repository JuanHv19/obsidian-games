package com.obsidiangames.service;

import com.obsidiangames.model.Usuario.Rol;
import com.obsidiangames.dto.RegistroDTO;
import com.obsidiangames.model.*;
import com.obsidiangames.repository.UsuarioRepository;
import com.obsidiangames.service.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@Transactional
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }
    public Usuario registrar(RegistroDTO datos) {
        String correo = datos.getCorreo().trim().toLowerCase(Locale.ROOT);
        if (usuarios.existsByCorreoIgnoreCase(correo)) throw new IllegalArgumentException("Este correo ya está registrado. Inicia sesión.");
        Usuario u = new Usuario(); u.setNombre(datos.getNombre().trim()); u.setCorreo(correo);
        u.setClave(encoder.encode(datos.getClave())); u.setRol(Rol.CLIENTE);
        return usuarios.saveAndFlush(u);
    }
    @Transactional(readOnly = true)
    public Usuario obtenerPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
    }
}
