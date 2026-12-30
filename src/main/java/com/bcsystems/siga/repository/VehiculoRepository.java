package com.bcsystems.siga.repository;
import com.bcsystems.siga.domain.Vehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface VehiculoRepository extends JpaRepository<Vehiculo, Integer> {
    List<Vehiculo> findByActivoTrueOrderByPlacasAsc();
    boolean existsByPlacasIgnoreCase(String placas);
    boolean existsByPlacasIgnoreCaseAndIdVehiculoNot(String placas, Integer idVehiculo);
}
