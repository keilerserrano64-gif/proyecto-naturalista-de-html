package com.naturalnet.repository;

import com.naturalnet.entity.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    /** Los productos de una categoría, buscada por su clave ("vitaminas"). */
    List<Producto> findByCategoriaClave(String clave);

    /**
     * Los productos de una compra, bloqueados hasta que termine la transacción (SELECT ... FOR UPDATE).
     * Así, si dos clientes compran la última unidad al mismo tiempo, el segundo espera
     * y ve que ya no quedan, en vez de vender una unidad que no existe.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id in :ids")
    List<Producto> findAllParaVender(@Param("ids") Collection<Long> ids);

    /** Suma unidades directamente en MySQL (existencias = existencias + cantidad), sin leer antes. */
    @Modifying
    @Query("update Producto p set p.existencias = p.existencias + :cantidad where p.id = :id")
    int devolverExistencias(@Param("id") Long id, @Param("cantidad") int cantidad);
}
