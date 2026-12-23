package com.obsidiangames.repository;

import com.obsidiangames.model.DetallePedido;
import org.springframework.data.jpa.repository.*;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Long> {
    @Modifying
    @Query("update DetallePedido d set d.producto = null where d.producto.id = :id")
    void desvincularProducto(Long id);
}
