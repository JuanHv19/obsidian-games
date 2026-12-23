package com.obsidiangames.service;

import com.obsidiangames.model.Usuario.Rol;
import com.obsidiangames.dto.CompraDTO;
import com.obsidiangames.model.*;
import com.obsidiangames.repository.*;
import com.obsidiangames.service.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.YearMonth;

@Service
@Transactional
public class PedidoService {
    private final PedidoRepository pedidos;
    private final ProductoRepository productos;
    private final UsuarioService usuarios;
    public PedidoService(PedidoRepository pedidos, ProductoRepository productos, UsuarioService usuarios) {
        this.pedidos = pedidos; this.productos = productos; this.usuarios = usuarios;
    }
    public BigDecimal calcularEnvio(BigDecimal subtotal, String zona) {
        return subtotal.compareTo(new BigDecimal("150.00")) >= 0 ? BigDecimal.ZERO : new BigDecimal("provincia".equals(zona) ? "15.00" : "10.00");
    }
    public Pedido comprar(String correo, CompraDTO datos, Map<Long, Integer> carrito) {
        Optional<Pedido> existente = buscarPorToken(datos.getToken(), correo);
        if (existente.isPresent()) return existente.get();
        if (carrito.isEmpty()) throw new IllegalArgumentException("Tu carrito está vacío");
        Usuario usuario = usuarios.obtenerPorCorreo(correo);
        if (usuario.getRol() != Rol.CLIENTE) throw new IllegalArgumentException("Usa una cuenta de comprador para realizar pedidos");
        validarPago(datos);
        Pedido pedido = new Pedido(); pedido.setUsuario(usuario); pedido.setToken(datos.getToken());
        pedido.setDireccion(datos.getDireccion().trim()); pedido.setCiudad(datos.getCiudad().trim());
        pedido.setZona(datos.getZona()); pedido.setMetodoPago(datos.getMetodoPago());
        BigDecimal subtotal = BigDecimal.ZERO;
        for (var item : new TreeMap<>(carrito).entrySet()) {
            Producto p = productos.bloquearPorId(item.getKey()).orElseThrow(() -> new IllegalArgumentException("Un juego del carrito ya no está disponible"));
            int cantidad = item.getValue();
            if (!p.getActivo() || cantidad < 1 || cantidad > 99 || p.getStock() < cantidad)
                throw new IllegalArgumentException("Stock insuficiente de " + p.getNombre() + ". Actualiza tu carrito.");
            DetallePedido detalle = new DetallePedido(); detalle.setPedido(pedido); detalle.setProducto(p);
            detalle.setNombreProducto(p.getNombre()); detalle.setPlataforma(p.getPlataforma());
            detalle.setPrecioUnitario(p.getPrecio()); detalle.setCantidad(cantidad);
            pedido.getDetalles().add(detalle); subtotal = subtotal.add(detalle.getImporte());
            p.setStock(p.getStock() - cantidad);
        }
        pedido.setSubtotal(subtotal); pedido.setEnvio(calcularEnvio(subtotal, datos.getZona()));
        pedido.setTotal(subtotal.add(pedido.getEnvio()));
        return pedidos.saveAndFlush(pedido);
    }
    @Transactional(readOnly = true)
    public List<Pedido> misPedidos(String correo) { return pedidos.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(correo); }
    @Transactional(readOnly = true)
    public List<Pedido> listar() { return pedidos.findAllByOrderByFechaDesc(); }
    @Transactional(readOnly = true)
    public Pedido obtenerParaUsuario(Long id, String correo, boolean admin) {
        Pedido p = pedidos.buscarConDetalles(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!admin && !p.getUsuario().getCorreo().equalsIgnoreCase(correo))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return p;
    }
    @Transactional(readOnly = true)
    public Optional<Pedido> buscarPorToken(String token, String correo) { return pedidos.findByTokenAndUsuarioCorreoIgnoreCase(token, correo); }
    private void validarPago(CompraDTO datos) {
        String tipo = datos.getMetodoPago();
        if ("yape".equals(tipo)) {
            if (!texto(datos.getCelularYape()).matches("9[0-9]{8}"))
                throw new IllegalArgumentException("Escribe un celular de 9 dígitos que empiece con 9");
            if (!texto(datos.getCodigoYape()).matches("[0-9]{6}"))
                throw new IllegalArgumentException("Escribe el código de aprobación de 6 dígitos");
        } else if ("credito".equals(tipo) || "debito".equals(tipo)) {
            String numero = texto(datos.getNumeroTarjeta()).replaceAll("[\\s-]", "");
            if (!numero.matches("[0-9]{13,19}"))
                throw new IllegalArgumentException("El número de tarjeta debe contener entre 13 y 19 dígitos");
            String titular = texto(datos.getTitular());
            if (titular.length() < 2 || titular.length() > 80)
                throw new IllegalArgumentException("Escribe el nombre del titular (entre 2 y 80 caracteres)");
            String vencimiento = texto(datos.getVencimiento());
            if (!vencimiento.matches("(0[1-9]|1[0-2])/[0-9]{2}"))
                throw new IllegalArgumentException("Escribe el vencimiento como MM/AA");
            YearMonth fecha = YearMonth.of(2000 + Integer.parseInt(vencimiento.substring(3)), Integer.parseInt(vencimiento.substring(0, 2)));
            if (fecha.isBefore(YearMonth.now()))
                throw new IllegalArgumentException("La tarjeta está vencida; revisa la fecha de vencimiento");
            if (!texto(datos.getCvv()).matches("[0-9]{3,4}"))
                throw new IllegalArgumentException("Escribe el código de seguridad de 3 o 4 dígitos");
            if (!texto(datos.getDocumento()).matches("[0-9]{8}"))
                throw new IllegalArgumentException("Escribe un DNI de 8 dígitos");
        } else throw new IllegalArgumentException("Selecciona un método de pago válido");
    }
    private String texto(String valor) { return valor == null ? "" : valor.trim(); }

}
