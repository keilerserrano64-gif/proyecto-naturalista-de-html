package com.naturalnet.repository;

import com.naturalnet.entity.EstadoVenta;
import com.naturalnet.entity.Venta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    /** Las compras de un cliente, la más nueva primero, con sus productos en la misma consulta. */
    @EntityGraph(attributePaths = {"detalles", "cliente"})
    List<Venta> findByClienteIdOrderByIdDesc(Long clienteId);

    /** Todas las ventas para el personal, la más nueva primero. */
    @EntityGraph(attributePaths = {"detalles", "cliente"})
    List<Venta> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"detalles", "cliente"})
    Optional<Venta> findWithDetallesById(Long id);

    long countByEstado(EstadoVenta estado);

    /** Plata de las ventas que no se cancelaron. */
    @Query("select coalesce(sum(v.total), 0) from Venta v where v.estado <> com.naturalnet.entity.EstadoVenta.CANCELADA")
    long totalVendido();
}
