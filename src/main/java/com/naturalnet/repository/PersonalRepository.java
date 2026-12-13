package com.naturalnet.repository;

import com.naturalnet.model.Personal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PersonalRepository extends JpaRepository<Personal, Long> {

    Optional<Personal> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    List<Personal> findAllByOrderByNombreAsc();
}
