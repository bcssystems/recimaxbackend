package com.bcsystems.siga.repository;

import com.bcsystems.siga.domain.RecepcionDetalle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.time.LocalDateTime;

public interface RecepcionDetalleRepository extends JpaRepository<RecepcionDetalle, Integer> {
    List<RecepcionDetalle> findByRecepcionIdRecepcion(Integer idRecepcion);

    List<RecepcionDetalle> findByRecepcionSucursalIdSucursal(Integer idSucursal);

    @Query("SELECT COALESCE(SUM(d.subtotal), 0) FROM RecepcionDetalle d WHERE d.recepcion.caja.idCaja = :idCaja AND d.recepcion.fechaRecepcion BETWEEN :inicio AND :fin")
    Double sumarComprasPorCajaYFecha(@Param("idCaja") Integer idCaja, @Param("inicio") LocalDateTime inicio, @Param("fin") LocalDateTime fin);
}
