package com.obsidiangames.repository;

import com.obsidiangames.model.Pedido;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    List<Pedido> findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(String correo);
    List<Pedido> findAllByOrderByFechaDesc();
    Optional<Pedido> findByTokenAndUsuarioCorreoIgnoreCase(String token, String correo);
    @EntityGraph(attributePaths = {"detalles", "usuario"})
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> buscarConDetalles(Long id);
}
