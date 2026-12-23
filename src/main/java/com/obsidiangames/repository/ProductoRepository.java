package com.obsidiangames.repository;

import com.obsidiangames.model.Producto;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    boolean existsByCategoriaId(Long id);
    long countByActivoTrue();
    @Query("select p from Producto p where p.activo = true and (:categoria is null or p.categoria.id = :categoria) and lower(p.nombre) like lower(concat('%', :q, '%')) order by p.id desc")
    List<Producto> buscar(Long categoria, String q);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> bloquearPorId(Long id);
}
