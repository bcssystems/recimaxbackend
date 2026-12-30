package com.bcsystems.siga.repository;
import com.bcsystems.siga.domain.Embarque;
import com.bcsystems.siga.domain.en.EstadoEmbarque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
public interface EmbarqueRepository extends JpaRepository<Embarque, Integer> {
    Page<Embarque> findByEstado(EstadoEmbarque estado, Pageable pageable);
    Optional<Embarque> findTopByOrderByIdEmbarqueDesc();
}
