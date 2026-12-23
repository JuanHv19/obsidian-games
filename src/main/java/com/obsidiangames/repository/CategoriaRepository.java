package com.obsidiangames.repository;

import com.obsidiangames.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
