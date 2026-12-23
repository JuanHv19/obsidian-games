package com.obsidiangames.config;

import com.obsidiangames.model.Usuario.Rol;
import com.obsidiangames.model.*;
import com.obsidiangames.repository.*;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.core.io.ClassPathResource;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.*;
import java.sql.*;
import javax.sql.DataSource;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component
public class DatosIniciales implements CommandLineRunner {
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final DataSource dataSource;
    private final PasswordEncoder encoder;
    @Value("${app.admin.correo}") private String correo;
    @Value("${app.admin.clave}") private String clave;
    @Value("${app.cliente-demo.clave:}") private String claveCliente;
    @Value("${app.datos-iniciales}") private boolean cargar;
    public DatosIniciales(CategoriaRepository categorias, ProductoRepository productos, UsuarioRepository usuarios,
                          DataSource dataSource, PasswordEncoder encoder) {
        this.categorias = categorias; this.productos = productos; this.usuarios = usuarios;
        this.dataSource = dataSource;
        this.encoder = encoder;
    }
    @Override
    @Transactional
    public void run(String... args) throws IOException, SQLException {
        quitarVersionAnterior();
        boolean baseNueva = usuarios.count() == 0;
        migrarClavesAnteriores();
        prepararCuentaDemo("Administrador", correo, clave, Rol.ADMIN);
        if (!claveCliente.isBlank()) {
            prepararCuentaDemo("Cliente de prueba", "cliente@example.org", claveCliente, Rol.CLIENTE);
        }
        if (!cargar || !baseNueva) return;
        if (productos.count() == 0 && categorias.count() == 0) {
            Map<String, Categoria> mapa = new HashMap<>();
            try (BufferedReader reader = lector("datos/categorias.tsv")) {
                for (String linea; (linea = reader.readLine()) != null;) {
                    String[] v = linea.split("\t"); Categoria c = new Categoria();
                    c.setNombre(v[1]); c.setDescripcion(v[2]); c.setColor(v[3]); c.setBanner("/img/banners/" + v[0] + ".svg");
                    mapa.put(v[0], categorias.save(c));
                }
            }
            try (BufferedReader reader = lector("datos/productos.tsv")) {
                for (String linea; (linea = reader.readLine()) != null;) {
                    String[] v = linea.split("\t", -1); Producto p = new Producto();
                    p.setNombre(v[0]); p.setCategoria(mapa.get(v[1])); p.setPlataforma(v[2]); p.setPrecio(new BigDecimal(v[3]));
                    p.setPrecioAnterior(v[4].isEmpty() ? null : new BigDecimal(v[4])); p.setValoracion(new BigDecimal(v[5]));
                    p.setImagen("/" + v[6]); p.setDescripcion(v[7]); p.setStock(20); productos.save(p);
                }
            }
        }
    }
    private void quitarVersionAnterior() throws SQLException {
        try (Connection conexion = dataSource.getConnection()) {
            boolean existe = false;
            try (ResultSet columnas = conexion.getMetaData().getColumns(conexion.getCatalog(), conexion.getSchema(), "%", "%")) {
                while (columnas.next()) {
                    if ("productos".equalsIgnoreCase(columnas.getString("TABLE_NAME"))
                            && "version".equalsIgnoreCase(columnas.getString("COLUMN_NAME"))) {
                        existe = true; break;
                    }
                }
            }
            if (existe) {
                try (Statement sentencia = conexion.createStatement()) {
                    sentencia.executeUpdate("ALTER TABLE productos DROP COLUMN version");
                }
            }
        }
    }
    private void prepararCuentaDemo(String nombre, String correo, String clave, Rol rol) {
        if (usuarios.findByCorreoIgnoreCase(correo).isPresent()) return;
        Usuario usuario = new Usuario();
        usuario.setNombre(nombre); usuario.setCorreo(correo.toLowerCase(Locale.ROOT));
        usuario.setClave(encoder.encode(clave)); usuario.setRol(rol);
        usuarios.save(usuario);
    }
    private void migrarClavesAnteriores() {
        for (Usuario usuario : usuarios.findAll()) {
            String clave = usuario.getClave();
            if (clave.startsWith("{bcrypt}")) clave = clave.substring(8);
            if (!clave.matches("\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}")) {
                clave = encoder.encode(clave);
            }
            if (!clave.equals(usuario.getClave())) {
                usuario.setClave(clave);
                usuarios.save(usuario);
            }
        }
    }
    private BufferedReader lector(String nombre) throws IOException {
        return new BufferedReader(new InputStreamReader(new ClassPathResource(nombre).getInputStream(), StandardCharsets.UTF_8));
    }
}
