package com.obsidiangames;

import com.obsidiangames.dto.*;
import com.obsidiangames.model.*;
import com.obsidiangames.model.Usuario.Rol;
import com.obsidiangames.repository.*;
import com.obsidiangames.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ObsidianGamesTests extends EntornoDePrueba {
    @Autowired MockMvc mvc;
    @Autowired CatalogoService catalogo;
    @Autowired UsuarioService usuarios;
    @Autowired PedidoService pedidos;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired PedidoRepository pedidoRepository;
    @Autowired PasswordEncoder encoder;

    @Test
    void protegeElPanelYNoAceptaOperacionesSinCsrf() throws Exception {
        mvc.perform(get("/admin")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin").with(user("cliente").roles("CLIENTE"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/categorias/guardar").with(user("admin@example.org").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("auth/login"));
    }

    @Test
    void elRegistroNoPermiteElegirRolAdministrador() throws Exception {
        String correo = UUID.randomUUID() + "@example.org";
        mvc.perform(post("/registro").with(csrf()).param("nombre", "Comprador Prueba")
                .param("correo", correo).param("clave", CLAVE_REGISTRO).param("confirmarClave", CLAVE_REGISTRO).param("rol", "ADMIN"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?registro"));
        Usuario u = usuarioRepository.findByCorreoIgnoreCase(correo).orElseThrow();
        assertEquals(Rol.CLIENTE, u.getRol());
        assertTrue(encoder.matches(CLAVE_REGISTRO, u.getClave()));
        assertNotEquals(CLAVE_REGISTRO, u.getClave());
        mvc.perform(post("/login").with(csrf()).param("correo", correo).param("clave", CLAVE_REGISTRO))
                .andExpect(status().is3xxRedirection()).andExpect(authenticated().withUsername(correo).withRoles("CLIENTE"));
        mvc.perform(post("/login").with(csrf()).param("correo", correo).param("clave", CLAVE_INVALIDA))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
    }

    @Test
    void lasDosCuentasDemoInicianSesionConPermisosDistintos() throws Exception {
        mvc.perform(post("/login").with(csrf()).param("correo", "admin@example.org").param("clave", CLAVE_ADMIN))
                .andExpect(status().is3xxRedirection()).andExpect(authenticated().withRoles("ADMIN"));
        var cliente = mvc.perform(post("/login").with(csrf()).param("correo", "cliente@example.org").param("clave", CLAVE_CLIENTE))
                .andExpect(status().is3xxRedirection()).andExpect(authenticated().withRoles("CLIENTE")).andReturn();
        var cookie = cliente.getResponse().getCookie(JwtService.COOKIE);
        assertNotNull(cookie);
        mvc.perform(get("/admin").cookie(cookie)).andExpect(status().isForbidden());
        mvc.perform(get("/compra").cookie(cookie)).andExpect(redirectedUrl("/carrito"));
    }

    @Test
    void validaLosCamposDelJuegoAntesDeGuardar() throws Exception {
        mvc.perform(post("/admin/productos/guardar").with(user("admin@example.org").roles("ADMIN")).with(csrf())
                .param("nombre", "").param("descripcion", "corta").param("plataforma", "")
                .param("precio", "-1").param("stock", "-1").param("valoracion", "9").param("categoriaId", ""))
                .andExpect(status().isOk()).andExpect(view().name("admin/productos/form"))
                .andExpect(model().attributeHasFieldErrors("producto", "nombre", "descripcion", "plataforma", "precio", "stock", "valoracion", "categoriaId"));
    }

    @Test
    void laCompraEsAtomicaYElReciboConservaSusDatos() {
        Usuario u = comprador();
        Producto primero = producto("Primero", 3);
        Producto segundo = producto("Segundo", 0);
        CompraDTO datos = compra();
        long antes = pedidoRepository.count();
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(primero.getId(), 1, segundo.getId(), 1)));
        assertEquals(3, catalogo.obtenerProducto(primero.getId()).getStock());
        assertEquals(antes, pedidoRepository.count());
        Pedido pedido = pedidos.comprar(u.getCorreo(), datos, Map.of(primero.getId(), 2));
        assertEquals(1, catalogo.obtenerProducto(primero.getId()).getStock());
        assertEquals(new BigDecimal("109.80"), pedido.getTotal());
        assertEquals(pedido.getId(), pedidos.comprar(u.getCorreo(), datos, Map.of(primero.getId(), 2)).getId());
        assertEquals(antes + 1, pedidoRepository.count());
        ProductoDTO cambio = dtoProducto(primero.getCategoria().getId(), "Nombre nuevo", 1);
        cambio.setPrecio(new BigDecimal("99.00"));
        catalogo.guardarProducto(primero.getId(), cambio);
        catalogo.eliminarProducto(primero.getId());
        Pedido guardado = pedidos.obtenerParaUsuario(pedido.getId(), u.getCorreo(), false);
        assertEquals("Primero", guardado.getDetalles().get(0).getNombreProducto());
        assertEquals(new BigDecimal("49.90"), guardado.getDetalles().get(0).getPrecioUnitario());
        Usuario otro = comprador();
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> pedidos.obtenerParaUsuario(pedido.getId(), otro.getCorreo(), false));
    }

    @Test
    void lasPaginasYLosFormulariosSeRenderizan() throws Exception {
        for (String ruta : List.of("/", "/catalogo", "/ofertas", "/nosotros", "/servicios", "/proveedores", "/cultura", "/faq", "/registro", "/carrito")) {
            mvc.perform(get(ruta)).andExpect(status().isOk());
        }
        for (String ruta : List.of("/admin", "/admin/productos", "/admin/categorias", "/admin/pedidos", "/admin/productos/nuevo", "/admin/categorias/nuevo")) {
            mvc.perform(get(ruta).with(user("admin@example.org").roles("ADMIN"))).andExpect(status().isOk());
        }
    }

    @Test
    void elCarritoYLaCompraFuncionanDesdeLosFormularios() throws Exception {
        Usuario u = comprador();
        Producto juego = producto("Compra desde formulario", 3);
        var agregado = mvc.perform(post("/carrito/agregar").with(csrf()).param("productoId", juego.getId().toString()).param("cantidad", "2"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var sesion = (org.springframework.mock.web.MockHttpSession) agregado.getRequest().getSession(false);
        mvc.perform(get("/carrito").session(sesion)).andExpect(status().isOk()).andExpect(model().attribute("cantidad", 2));
        mvc.perform(get("/compra").session(sesion)).andExpect(status().is3xxRedirection());
        var formulario = mvc.perform(get("/compra").session(sesion).with(user(u.getCorreo()).roles("CLIENTE")))
                .andExpect(status().isOk()).andReturn();
        CompraDTO compra = (CompraDTO) formulario.getModelAndView().getModel().get("compra");
        var resultado = mvc.perform(post("/compra").session(sesion).with(user(u.getCorreo()).roles("CLIENTE")).with(csrf())
                .param("direccion", "Av. Los Juegos 123").param("ciudad", "Lima").param("zona", "lima")
                .param("metodoPago", "yape").param("celularYape", "900000001").param("codigoYape", "123456").param("token", compra.getToken()))
                .andExpect(status().is3xxRedirection()).andReturn();
        String recibo = resultado.getResponse().getRedirectedUrl();
        mvc.perform(get(recibo).with(user(u.getCorreo()).roles("CLIENTE"))).andExpect(status().isOk());
        mvc.perform(get("/mis-pedidos").with(user(u.getCorreo()).roles("CLIENTE"))).andExpect(status().isOk());
        mvc.perform(get("/carrito").session(sesion)).andExpect(status().isOk()).andExpect(model().attribute("cantidad", 0));
        assertEquals(1, catalogo.obtenerProducto(juego.getId()).getStock());
    }

    @Test
    void elAdministradorPuedeGuardarYEditarUnJuegoDesdeLaWeb() throws Exception {
        Producto juego = producto("Juego antes de editar", 2);
        String id = juego.getId().toString();
        mvc.perform(post("/admin/productos/" + id + "/guardar").with(user("admin@example.org").roles("ADMIN")).with(csrf())
                .param("nombre", "Juego editado desde formulario").param("descripcion", "Descripcion editada desde la web de la tienda")
                .param("plataforma", "PC / PS5").param("precio", "59.90").param("stock", "5").param("valoracion", "4.5")
                .param("categoriaId", juego.getCategoria().getId().toString()).param("imagen", "/img/covers/sin-portada.svg").param("activo", "true"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/productos"));
        assertEquals("Juego editado desde formulario", catalogo.obtenerProducto(juego.getId()).getNombre());
        mvc.perform(get("/catalogo").param("q", "Juego editado desde formulario"))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Juego editado desde formulario")));
        mvc.perform(post("/admin/productos/" + id + "/eliminar").with(user("admin@example.org").roles("ADMIN")).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> catalogo.obtenerProducto(juego.getId()));
    }

    @Test
    void validaLosDatosDeCreditoYDebitoAntesDeComprar() {
        Usuario u = comprador(); Producto juego = producto("Pago con tarjeta", 4);
        CompraDTO datos = compra(); datos.setMetodoPago("credito");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        datos.setNumeroTarjeta("1234 5678 9012 3456"); datos.setTitular("Comprador de prueba"); datos.setVencimiento("01/20");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        datos.setVencimiento("12/34"); datos.setDocumento("12345678");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        datos.setCvv("123"); datos.setDocumento("123");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        assertEquals(4, catalogo.obtenerProducto(juego.getId()).getStock());
        datos.setDocumento("12345678");
        assertEquals("credito", pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)).getMetodoPago());
        datos.setToken(UUID.randomUUID().toString()); datos.setMetodoPago("debito");
        datos.setNumeroTarjeta("123456789012");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        datos.setNumeroTarjeta("1234 5678 9012 3456 789"); datos.setCvv("1234");
        assertEquals("debito", pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)).getMetodoPago());
        datos.setToken(UUID.randomUUID().toString()); datos.setNumeroTarjeta("12345678901234567890");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
    }

    @Test
    void yapeValidaElCelularYElFormatoDelCodigoAntesDeComprar() {
        Usuario u = comprador(); Producto juego = producto("Yape de prueba", 2);
        CompraDTO datos = compra(); datos.setCelularYape("123");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        datos.setCelularYape("900000001"); datos.setCodigoYape("");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        datos.setCodigoYape("12345");
        assertThrows(IllegalArgumentException.class, () -> pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)));
        assertEquals(2, catalogo.obtenerProducto(juego.getId()).getStock());
        datos.setCodigoYape("654321");
        assertEquals("yape", pedidos.comprar(u.getCorreo(), datos, Map.of(juego.getId(), 1)).getMetodoPago());
    }

    private Usuario comprador() {
        RegistroDTO d = new RegistroDTO(); d.setNombre("Comprador de prueba"); d.setCorreo(UUID.randomUUID() + "@example.org");
        d.setClave(CLAVE_REGISTRO); d.setConfirmarClave(CLAVE_REGISTRO); return usuarios.registrar(d);
    }
    private Producto producto(String nombre, int stock) {
        CategoriaDTO c = new CategoriaDTO(); c.setNombre("Género " + UUID.randomUUID()); c.setDescripcion("Categoría de prueba de compras");
        return catalogo.guardarProducto(null, dtoProducto(catalogo.guardarCategoria(null, c).getId(), nombre, stock));
    }
    private ProductoDTO dtoProducto(Long categoriaId, String nombre, int stock) {
        ProductoDTO p = new ProductoDTO(); p.setCategoriaId(categoriaId); p.setNombre(nombre);
        p.setDescripcion("Descripción de un juego para las pruebas"); p.setPlataforma("PC");
        p.setPrecio(new BigDecimal("49.90")); p.setStock(stock); return p;
    }
    private CompraDTO compra() {
        CompraDTO d = new CompraDTO(); d.setDireccion("Av. Los Juegos 123"); d.setCiudad("Lima");
        d.setZona("lima"); d.setMetodoPago("yape"); d.setCelularYape("900000001"); d.setCodigoYape("123456"); d.setToken(UUID.randomUUID().toString()); return d;
    }
}
