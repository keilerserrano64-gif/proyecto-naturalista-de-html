package com.naturalnet.repository;

import com.naturalnet.entity.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    /** Busca una categoría por su clave ("tes"). Vacío si no existe. */
    Optional<Categoria> findByClave(String clave);
}
