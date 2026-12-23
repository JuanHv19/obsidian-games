package com.obsidiangames;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.obsidiangames.model.Usuario;
import com.obsidiangames.dto.CategoriaDTO;
import com.obsidiangames.dto.ProductoDTO;
import com.obsidiangames.dto.CompraDTO;
import com.obsidiangames.repository.UsuarioRepository;
import com.obsidiangames.service.CatalogoService;
import com.obsidiangames.service.JwtService;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:obsidian_jwt_pruebas;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class JwtApiTests extends EntornoDePrueba {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired UsuarioRepository usuarios;
    @Autowired PasswordEncoder encoder;
    @Autowired CatalogoService catalogo;

    @Test
    void elLoginDevuelveJwtConFirmaRolYVencimientoSinCrearSesion() throws Exception {
        var resultado = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"admin@example.org\",\"clave\":\"" + CLAVE_ADMIN + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(1800))
                .andExpect(jsonPath("$.usuario.rol").value("ADMIN"))
                .andExpect(jsonPath("$.usuario.clave").doesNotExist()).andReturn();
        String token = JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
        assertEquals(3, token.split("\\.").length);
        Jwt datos = jwt.validar(token);
        assertEquals("admin@example.org", datos.getSubject());
        assertEquals("ADMIN", datos.getClaimAsString("rol"));
        assertTrue(datos.getExpiresAt().isAfter(Instant.now()));
        assertNull(resultado.getRequest().getSession(false));
        assertEquals(0, resultado.getResponse().getCookies().length);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.correo").value("admin@example.org"))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }

    @Test
    void rechazaCredencialesIncorrectasYSolicitudesSinJwt() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"admin@example.org\",\"clave\":\"" + CLAVE_INVALIDA + "\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/productos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/productos").header("Authorization", "Bearer " + UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"no-es-correo\",\"clave\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.correo").exists());
    }

    @Test
    void rechazaJwtConFirmaOPermisosManipulados() throws Exception {
        String token = login("cliente@example.org", CLAVE_CLIENTE);
        String[] partes = token.split("\\.");
        String carga = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
        String modificada = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(carga.replace("CLIENTE", "ADMIN").getBytes(StandardCharsets.UTF_8));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + partes[0] + "." + modificada + "." + partes[2]))
                .andExpect(status().isUnauthorized());
        String firma = (partes[2].startsWith("A") ? "B" : "A") + partes[2].substring(1);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + partes[0] + "." + partes[1] + "." + firma))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaJwtVencidoSinVencimientoODeOtroEmisor() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + firmado("obsidian-games", Instant.now().minusSeconds(300))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + firmado("otra-tienda", Instant.now().plusSeconds(300))))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + firmado("obsidian-games", null)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elClientePuedeConsultarPeroNoAdministrar() throws Exception {
        String token = login("cliente@example.org", CLAVE_CLIENTE);
        mvc.perform(get("/api/productos").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/mis-pedidos").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(get("/api/pedidos").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(categoria("Bloqueada")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/productos/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorCompletaElCrudDeCategoriasYJuegos() throws Exception {
        String token = login("admin@example.org", CLAVE_ADMIN);
        String c = mvc.perform(post("/api/categorias").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(categoria("Género API " + UUID.randomUUID())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long categoriaId = ((Number) JsonPath.read(c, "$.id")).longValue();
        mvc.perform(put("/api/categorias/" + categoriaId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(categoria("Género editado " + UUID.randomUUID())))
                .andExpect(status().isOk());
        String p = mvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(producto(categoriaId, "Juego API", "49.90", 4)))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(p, "$.id")).longValue();
        mvc.perform(get("/api/productos/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Juego API"));
        mvc.perform(delete("/api/categorias/" + categoriaId).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/productos/" + id).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(producto(categoriaId, "Juego API editado", "59.90", 7)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.precio").value(59.90)).andExpect(jsonPath("$.stock").value(7));
        mvc.perform(get("/catalogo").param("q", "Juego API editado"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Juego API editado")));
        mvc.perform(delete("/api/productos/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/productos/" + id).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/categorias/" + categoriaId).header("Authorization", "Bearer " + token)).andExpect(status().isNoContent());
        mvc.perform(get("/api/categorias/" + categoriaId).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
    }

    @Test
    void lasValidacionesImpidenGuardarUnJuegoInvalidoDesdeLaApi() throws Exception {
        String token = login("admin@example.org", CLAVE_ADMIN);
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(producto(1, "", "-1", -2)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.precio").exists()).andExpect(jsonPath("$.errores.stock").exists());
    }

    @Test
    void elRegistroUsaBcryptYNoPermiteElegirElRolAdministrador() throws Exception {
        String correo = "api-" + UUID.randomUUID() + "@example.org";
        String cuerpo = "{\"nombre\":\"María Torres\",\"correo\":\"" + correo
                + "\",\"clave\":\"" + CLAVE_CLIENTE + "\",\"confirmarClave\":\"" + CLAVE_CLIENTE + "\",\"rol\":\"ADMIN\"}";
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.clave").doesNotExist());
        Usuario u = usuarios.findByCorreoIgnoreCase(correo).orElseThrow();
        assertNotEquals(CLAVE_CLIENTE, u.getClave());
        assertTrue(u.getClave().startsWith("$2"));
        assertTrue(encoder.matches(CLAVE_CLIENTE, u.getClave()));
        String token = login(correo, CLAVE_CLIENTE);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("María Torres"));
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elLoginWebUsaLaCookieJwtYNoRestauraLaIdentidadDesdeLaSesion() throws Exception {
        var login = mvc.perform(post("/login").with(csrf()).param("correo", "admin@example.org").param("clave", CLAVE_ADMIN))
                .andExpect(status().is3xxRedirection()).andReturn();
        Cookie cookie = login.getResponse().getCookie(JwtService.COOKIE);
        assertNotNull(cookie);
        assertTrue(cookie.isHttpOnly());
        assertEquals("Lax", cookie.getAttribute("SameSite"));
        assertEquals("admin@example.org", jwt.validar(cookie.getValue()).getSubject());
        MockHttpSession sesion = (MockHttpSession) login.getRequest().getSession(false);
        if (sesion != null) {
            assertNull(sesion.getAttribute("SPRING_SECURITY_CONTEXT"));
            mvc.perform(get("/admin").session(sesion)).andExpect(status().is3xxRedirection());
        }
        mvc.perform(get("/admin").cookie(cookie)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(status().isUnauthorized());
        mvc.perform(post("/logout").with(csrf()).cookie(cookie))
                .andExpect(status().is3xxRedirection()).andExpect(cookie().maxAge(JwtService.COOKIE, 0));
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
    }

    @Test
    void unaCookieJwtInvalidaRedirigeAlLogin() throws Exception {
        mvc.perform(get("/admin").cookie(new Cookie(JwtService.COOKIE, UUID.randomUUID().toString())))
                .andExpect(status().is3xxRedirection()).andExpect(cookie().maxAge(JwtService.COOKIE, 0));
    }

    @Test
    void elCarritoSeConservaAlIniciarSesionYLaCompraUsaJwt() throws Exception {
        CategoriaDTO categoria = new CategoriaDTO();
        categoria.setNombre("Compra JWT " + UUID.randomUUID());
        categoria.setDescripcion("Categoría para comprobar el carrito con JWT");
        ProductoDTO datos = new ProductoDTO();
        datos.setNombre("Compra con autenticación JWT");
        datos.setDescripcion("Juego registrado para comprobar una compra completa con JWT");
        datos.setPlataforma("PC");datos.setStock(3);datos.setPrecio(new java.math.BigDecimal("49.90"));
        datos.setCategoriaId(catalogo.guardarCategoria(null, categoria).getId());
        var juego = catalogo.guardarProducto(null, datos);
        var agregado = mvc.perform(post("/carrito/agregar").with(csrf())
                .param("productoId", juego.getId().toString()).param("cantidad", "2"))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession sesion = (MockHttpSession) agregado.getRequest().getSession(false);
        assertNotNull(sesion);
        var ingreso = mvc.perform(post("/login").session(sesion).with(csrf())
                .param("correo", "cliente@example.org").param("clave", CLAVE_CLIENTE))
                .andExpect(status().is3xxRedirection()).andReturn();
        Cookie cookie = ingreso.getResponse().getCookie(JwtService.COOKIE);
        sesion = (MockHttpSession) ingreso.getRequest().getSession(false);
        var formulario = mvc.perform(get("/compra").cookie(cookie).session(sesion))
                .andExpect(status().isOk()).andExpect(model().attribute("cantidad", 2)).andReturn();
        CompraDTO compra = (CompraDTO) formulario.getModelAndView().getModel().get("compra");
        String recibo = mvc.perform(post("/compra").cookie(cookie).session(sesion).with(csrf())
                .param("direccion", "Av. Los Juegos 123").param("ciudad", "Lima").param("zona", "lima")
                .param("metodoPago", "yape").param("celularYape", "900000001")
                .param("codigoYape", "123456").param("token", compra.getToken()))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertNotNull(recibo);
        assertTrue(recibo.startsWith("/pedidos/"));
        mvc.perform(get(recibo).cookie(cookie)).andExpect(status().isOk());
        assertEquals(1, catalogo.obtenerProducto(juego.getId()).getStock());
        mvc.perform(get("/carrito").session(sesion)).andExpect(model().attribute("cantidad", 0));
    }

    @Test
    void losCambiosDeRolInvalidanLosPermisosDelJwtAnterior() throws Exception {
        String correo = "rol-" + UUID.randomUUID() + "@example.org";
        Usuario u = new Usuario();
        u.setNombre("Cambio de rol");u.setCorreo(correo);u.setClave(encoder.encode(CLAVE_CLIENTE));
        usuarios.saveAndFlush(u);
        String token = login(correo, CLAVE_CLIENTE);
        u.setRol(Usuario.Rol.ADMIN);usuarios.saveAndFlush(u);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        String nuevo = login(correo, CLAVE_CLIENTE);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + nuevo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ADMIN"));
        usuarios.delete(u);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + nuevo)).andExpect(status().isUnauthorized());
    }

    private String login(String correo, String clave) throws Exception {
        String respuesta = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private String firmado(String emisor, Instant vencimiento) {
        var clave = new SecretKeySpec(Base64.getDecoder().decode(SECRETO), "HmacSHA256");
        var emisorJwt = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
        var datos = JwtClaimsSet.builder().issuer(emisor).subject("admin@example.org")
                .issuedAt(Instant.now().minusSeconds(600)).claim("rol", "ADMIN");
        if (vencimiento != null) datos.expiresAt(vencimiento);
        return emisorJwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), datos.build())).getTokenValue();
    }

    private String categoria(String nombre) {
        return "{\"nombre\":\"" + nombre + "\",\"descripcion\":\"Categoría registrada desde la API\",\"color\":\"#7c3aed\",\"banner\":\"/img/banners/accion.svg\"}";
    }

    private String producto(long categoriaId, String nombre, String precio, int stock) {
        return "{\"nombre\":\"" + nombre + "\",\"descripcion\":\"Juego registrado desde las pruebas de la API\",\"plataforma\":\"PC\",\"precio\":"
                + precio + ",\"stock\":" + stock + ",\"valoracion\":4.5,\"categoriaId\":" + categoriaId + "}";
    }
}
