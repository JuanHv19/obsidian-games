package com.obsidiangames;

import com.obsidiangames.config.DatosIniciales;
import com.obsidiangames.model.Usuario;
import com.obsidiangames.repository.*;
import com.obsidiangames.service.CatalogoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:obsidian_seed_pruebas;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "app.datos-iniciales=true"
})
class DatosInicialesTests extends EntornoDePrueba {
    @Autowired ProductoRepository productos;
    @Autowired CategoriaRepository categorias;
    @Autowired UsuarioRepository usuarios;
    @Autowired CatalogoService catalogo;
    @Autowired DatosIniciales iniciales;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;

    @Test
    void conservaLosDatosYMigraLasClavesAnterioresUnaSolaVez() throws Exception {
        assertEquals(14, productos.count());
        assertEquals(6, categorias.count());
        assertEquals(2, usuarios.count());
        var admin = usuarios.findByCorreoIgnoreCase("admin@example.org").orElseThrow();
        var cliente = usuarios.findByCorreoIgnoreCase("cliente@example.org").orElseThrow();
        assertTrue(encoder.matches(CLAVE_ADMIN, admin.getClave()));
        assertTrue(encoder.matches(CLAVE_CLIENTE, cliente.getClave()));
        assertNotEquals(CLAVE_ADMIN, admin.getClave());
        assertEquals(Usuario.Rol.CLIENTE, cliente.getRol());
        assertEquals("Cliente de prueba", cliente.getNombre());
        Long adminId = admin.getId();
        Long clienteId = cliente.getId();
        String hashCliente = cliente.getClave();
        cliente.setNombre("Cliente actualizado");
        cliente.setClave("{bcrypt}" + hashCliente);
        usuarios.saveAndFlush(cliente);
        admin.setClave(CLAVE_NUEVA);
        usuarios.saveAndFlush(admin);
        Usuario anterior = new Usuario();
        anterior.setNombre("Usuario anterior");
        anterior.setCorreo("anterior@example.org");
        anterior.setClave(CLAVE_PREVIA);
        usuarios.saveAndFlush(anterior);
        Long anteriorId = anterior.getId();
        var juego = productos.findAll().get(0);
        Long juegoId = juego.getId();
        Integer stock = juego.getStock();
        jdbc.execute("ALTER TABLE productos ADD COLUMN version BIGINT DEFAULT 0");
        iniciales.run();
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE LOWER(TABLE_NAME) = 'productos' AND LOWER(COLUMN_NAME) = 'version'", Integer.class));
        assertEquals(14, productos.count());
        assertEquals(stock, productos.findById(juegoId).orElseThrow().getStock());
        var clienteActualizado = usuarios.findByCorreoIgnoreCase("cliente@example.org").orElseThrow();
        assertEquals(clienteId, clienteActualizado.getId());
        assertEquals("Cliente actualizado", clienteActualizado.getNombre());
        assertEquals(hashCliente, clienteActualizado.getClave());
        var adminActualizado = usuarios.findByCorreoIgnoreCase("admin@example.org").orElseThrow();
        assertEquals(adminId, adminActualizado.getId());
        assertTrue(encoder.matches(CLAVE_NUEVA, adminActualizado.getClave()));
        assertTrue(encoder.matches(CLAVE_PREVIA, usuarios.findById(anteriorId).orElseThrow().getClave()));
        String hashAdmin = adminActualizado.getClave();
        for (var p : productos.findAll()) catalogo.eliminarProducto(p.getId());
        for (var c : categorias.findAll()) catalogo.eliminarCategoria(c.getId());
        iniciales.run();
        assertEquals(0, productos.count());
        assertEquals(0, categorias.count());
        assertEquals(3, usuarios.count());
        assertEquals(hashAdmin, usuarios.findById(adminId).orElseThrow().getClave());
        assertEquals(clienteId, usuarios.findByCorreoIgnoreCase("cliente@example.org").orElseThrow().getId());
    }
}
