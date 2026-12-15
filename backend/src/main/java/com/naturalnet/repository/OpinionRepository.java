package com.naturalnet.repository;

import com.naturalnet.entity.Opinion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OpinionRepository extends JpaRepository<Opinion, Long> {

    /** Las más nuevas primero; si son del mismo día, la última que llegó va arriba. */
    List<Opinion> findAllByOrderByFechaDescIdDesc();

    /** Promedio de estrellas, o null si todavía no hay opiniones. */
    @Query("select avg(o.estrellas) from Opinion o")
    Double promedio();
}
