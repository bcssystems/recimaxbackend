package com.bcsystems.siga.repository;

import com.bcsystems.siga.domain.FondoCajaInicial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface FondoCajaInicialRepository extends JpaRepository<FondoCajaInicial, Integer> {
    List<FondoCajaInicial> findByCajaIdCajaAndFechaAperturaBetween(Integer idCaja, LocalDateTime inicio, LocalDateTime fin);
    java.util.Optional<FondoCajaInicial> findFirstByCajaIdCajaAndTipoPagoIdTipoPagoOrderByFechaAperturaDesc(Integer idCaja, Integer idTipoPago);
}
