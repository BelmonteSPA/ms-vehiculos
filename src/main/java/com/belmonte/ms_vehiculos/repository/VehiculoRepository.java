package com.belmonte.ms_vehiculos.repository;

import com.belmonte.ms_vehiculos.model.Vehiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehiculoRepository extends JpaRepository<Vehiculo, Long> {

    Optional<Vehiculo> findByPatente(String patente);

    Optional<Vehiculo> findByCodigoQr(String codigoQr);

    //vehiculo activo que tiene asignado un conductor
    Optional<Vehiculo> findByIdConductorAndActivoTrue(Long idConductor);

    List<Vehiculo> findByActivoTrue();

    //activos y sin conductor: los que el administrador puede asignar
    List<Vehiculo> findByActivoTrueAndIdConductorIsNull();

    boolean existsByPatente(String patente);

    boolean existsByPatenteAndIdVehiculoNot(String patente, Long idVehiculo);
}
