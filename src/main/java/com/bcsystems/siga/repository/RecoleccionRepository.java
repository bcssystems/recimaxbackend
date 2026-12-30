package com.bcsystems.siga.repository;
import com.bcsystems.siga.domain.Recoleccion;
import com.bcsystems.siga.domain.en.EstadoRecoleccion;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RecoleccionRepository extends JpaRepository<Recoleccion,Integer>{ Page<Recoleccion> findByEstado(EstadoRecoleccion estado,Pageable pageable); }
