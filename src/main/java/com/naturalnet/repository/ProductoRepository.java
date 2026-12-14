package com.naturalnet.repository;

import com.naturalnet.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Los productos de una categoría, buscada por su clave ("vitaminas"). */
    List<Producto> findByCategoriaClave(String clave);
}
