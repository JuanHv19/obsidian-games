package com.obsidiangames.service;

import com.obsidiangames.dto.*;
import com.obsidiangames.model.Producto;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;
import java.util.*;

@Service
@SessionScope
public class CarritoService {
    private final Map<Long, Integer> items = new TreeMap<>();
    private final CatalogoService productos;
    private String token;
    public CarritoService(CatalogoService productos) { this.productos = productos; }
    public synchronized void agregar(Long id, int cantidad) {
        if (cantidad < 1 || cantidad > 9) throw new IllegalArgumentException("Selecciona entre 1 y 9 unidades");
        Producto p = productos.obtenerProducto(id);
        int nueva = items.getOrDefault(id, 0) + cantidad;
        if (!p.getActivo() || nueva > p.getStock() || nueva > 99)
            throw new IllegalArgumentException("No hay stock suficiente para esa cantidad de " + p.getNombre());
        items.put(id, nueva); token = null;
    }
    public synchronized void cambiar(Long id, int cantidad) {
        if (!items.containsKey(id)) return;
        if (cantidad < 1) { quitar(id); return; }
        Producto p = productos.obtenerProducto(id);
        if (!p.getActivo() || cantidad > p.getStock() || cantidad > 99)
            throw new IllegalArgumentException("La cantidad supera el stock disponible");
        items.put(id, cantidad); token = null;
    }
    public synchronized void quitar(Long id) { items.remove(id); token = null; }
    public synchronized void vaciar() { items.clear(); token = null; }
    public synchronized Map<Long, Integer> copiar() { return new TreeMap<>(items); }
    public synchronized String token() { if (token == null) token = UUID.randomUUID().toString(); return token; }
    public synchronized boolean tokenValido(String valor) { return token != null && token.equals(valor); }
    public synchronized Map<Producto, Integer> detallar() {
        Map<Producto, Integer> lineas = new LinkedHashMap<>();
        Iterator<Map.Entry<Long, Integer>> it = items.entrySet().iterator();
        while (it.hasNext()) {
            var item = it.next();
            try {
                Producto p = productos.obtenerProducto(item.getKey());
                if (!p.getActivo()) { it.remove(); token = null; continue; }
                lineas.put(p, item.getValue());
            } catch (org.springframework.web.server.ResponseStatusException ex) {
                it.remove(); token = null;
            }
        }
        return lineas;
    }

    public synchronized int cantidad() {
        int total = 0;
        for (int cantidad : items.values()) total += cantidad;
        return total;
    }

    public synchronized java.math.BigDecimal subtotal() {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (var item : detallar().entrySet()) {
            total = total.add(item.getKey().getPrecio().multiply(java.math.BigDecimal.valueOf(item.getValue())));
        }
        return total;
    }
}
