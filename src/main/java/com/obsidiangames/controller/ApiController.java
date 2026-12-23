package com.obsidiangames.controller;

import com.obsidiangames.dto.CategoriaDTO;
import com.obsidiangames.dto.LoginDTO;
import com.obsidiangames.dto.ProductoDTO;
import com.obsidiangames.dto.RegistroDTO;
import com.obsidiangames.model.Categoria;
import com.obsidiangames.model.Pedido;
import com.obsidiangames.model.Producto;
import com.obsidiangames.model.Usuario;
import com.obsidiangames.service.CatalogoService;
import com.obsidiangames.service.JwtService;
import com.obsidiangames.service.PedidoService;
import com.obsidiangames.service.UsuarioService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final AuthenticationManager autenticacion;
    private final JwtService jwt;
    private final UsuarioService usuarios;
    private final CatalogoService catalogo;
    private final PedidoService pedidos;

    public ApiController(AuthenticationManager autenticacion, JwtService jwt, UsuarioService usuarios,
                         CatalogoService catalogo, PedidoService pedidos) {
        this.autenticacion = autenticacion;
        this.jwt = jwt;
        this.usuarios = usuarios;
        this.catalogo = catalogo;
        this.pedidos = pedidos;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<SesionRespuesta> login(@Valid @RequestBody LoginDTO datos) {
        Authentication auth = autenticacion.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(datos.correo().trim(), datos.clave()));
        var token = jwt.crear(auth);
        long segundos = Duration.between(token.getIssuedAt(), token.getExpiresAt()).toSeconds();
        var respuesta = new SesionRespuesta(token.getTokenValue(), "Bearer", segundos,
                usuario(usuarios.obtenerPorCorreo(auth.getName())));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(respuesta);
    }

    @PostMapping("/auth/registro")
    public ResponseEntity<UsuarioRespuesta> registro(@Valid @RequestBody RegistroDTO datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuario(usuarios.registrar(datos)));
    }

    @GetMapping("/auth/me")
    public UsuarioRespuesta cuenta(Authentication auth) {
        return usuario(usuarios.obtenerPorCorreo(auth.getName()));
    }

    @GetMapping("/productos")
    public List<ProductoRespuesta> productos(@RequestParam(required = false) Long categoria,
                                            @RequestParam(defaultValue = "") String q) {
        return catalogo.buscarProductos(categoria, q).stream().map(this::producto).toList();
    }

    @GetMapping("/productos/{id}")
    public ProductoRespuesta producto(@PathVariable Long id, Authentication auth) {
        Producto p = catalogo.obtenerProducto(id);
        if (!p.getActivo() && !esAdmin(auth)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return producto(p);
    }

    @PostMapping("/productos")
    public ResponseEntity<ProductoRespuesta> crearProducto(@Valid @RequestBody ProductoDTO datos) {
        Producto p = catalogo.guardarProducto(null, datos);
        return ResponseEntity.created(URI.create("/api/productos/" + p.getId())).body(producto(p));
    }

    @PutMapping("/productos/{id}")
    public ProductoRespuesta editarProducto(@PathVariable Long id, @Valid @RequestBody ProductoDTO datos) {
        return producto(catalogo.guardarProducto(id, datos));
    }

    @DeleteMapping("/productos/{id}")
    public ResponseEntity<Void> eliminarProducto(@PathVariable Long id) {
        catalogo.eliminarProducto(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/categorias")
    public List<CategoriaRespuesta> categorias() {
        return catalogo.listarCategorias().stream().map(this::categoria).toList();
    }

    @GetMapping("/categorias/{id}")
    public CategoriaRespuesta categoria(@PathVariable Long id) {
        return categoria(catalogo.obtenerCategoria(id));
    }

    @PostMapping("/categorias")
    public ResponseEntity<CategoriaRespuesta> crearCategoria(@Valid @RequestBody CategoriaDTO datos) {
        Categoria c = catalogo.guardarCategoria(null, datos);
        return ResponseEntity.created(URI.create("/api/categorias/" + c.getId())).body(categoria(c));
    }

    @PutMapping("/categorias/{id}")
    public CategoriaRespuesta editarCategoria(@PathVariable Long id, @Valid @RequestBody CategoriaDTO datos) {
        return categoria(catalogo.guardarCategoria(id, datos));
    }

    @DeleteMapping("/categorias/{id}")
    public ResponseEntity<Void> eliminarCategoria(@PathVariable Long id) {
        catalogo.eliminarCategoria(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/pedidos")
    public List<PedidoRespuesta> pedidos() {
        return pedidos.listar().stream().map(this::pedido).toList();
    }

    @GetMapping("/mis-pedidos")
    public List<PedidoRespuesta> misPedidos(Authentication auth) {
        return pedidos.misPedidos(auth.getName()).stream().map(this::pedido).toList();
    }

    @GetMapping("/pedidos/{id}")
    public PedidoRespuesta pedido(@PathVariable Long id, Authentication auth) {
        return pedido(pedidos.obtenerParaUsuario(id, auth.getName(), esAdmin(auth)));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<?> credencialesInvalidas(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensaje", "Correo o contraseña incorrectos"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> formularioInvalido(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ex.getBindingResult().getGlobalErrors().forEach(e -> errores.putIfAbsent("formulario", e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(Map.of("mensaje", "Revisa los datos ingresados", "errores", errores));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> operacionInvalida(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", ex.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> registroDuplicado(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", "El registro está duplicado o relacionado con otros datos"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> recursoNoDisponible(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("mensaje",
                ex.getReason() == null ? "Recurso no disponible" : ex.getReason()));
    }

    private boolean esAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private UsuarioRespuesta usuario(Usuario u) {
        return new UsuarioRespuesta(u.getId(), u.getNombre(), u.getCorreo(), u.getRol().name());
    }

    private CategoriaRespuesta categoria(Categoria c) {
        return new CategoriaRespuesta(c.getId(), c.getNombre(), c.getDescripcion(), c.getColor(), c.getBanner());
    }

    private ProductoRespuesta producto(Producto p) {
        return new ProductoRespuesta(p.getId(), p.getNombre(), p.getDescripcion(), p.getPlataforma(),
                p.getPrecio(), p.getPrecioAnterior(), p.getValoracion(), p.getStock(), p.getImagen(),
                p.getActivo(), p.getCategoria().getId(), p.getCategoria().getNombre());
    }

    private PedidoRespuesta pedido(Pedido p) {
        return new PedidoRespuesta(p.getId(), p.getCodigo(), p.getFecha(), p.getUsuario().getCorreo(),
                p.getMetodoPago(), p.getSubtotal(), p.getEnvio(), p.getTotal());
    }

    public record UsuarioRespuesta(Long id, String nombre, String correo, String rol) {}
    public record SesionRespuesta(String token, String tipo, long expiraEnSegundos, UsuarioRespuesta usuario) {}
    public record CategoriaRespuesta(Long id, String nombre, String descripcion, String color, String banner) {}
    public record ProductoRespuesta(Long id, String nombre, String descripcion, String plataforma,
            BigDecimal precio, BigDecimal precioAnterior, BigDecimal valoracion, Integer stock,
            String imagen, boolean activo, Long categoriaId, String categoriaNombre) {}
    public record PedidoRespuesta(Long id, String codigo, LocalDateTime fecha, String comprador,
            String metodoPago, BigDecimal subtotal, BigDecimal envio, BigDecimal total) {}
}
