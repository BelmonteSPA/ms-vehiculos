package com.belmonte.ms_vehiculos.config;

import com.belmonte.ms_vehiculos.model.Vehiculo;
import com.belmonte.ms_vehiculos.repository.VehiculoRepository;
import com.belmonte.ms_vehiculos.service.VehiculoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/**
 * Carga 25 vehiculos inventados (el anexo prohibe usar datos reales).
 * Solo corre en el perfil "dev" y unicamente si la tabla esta vacia.
 * Los vehiculos 1 a 20 son de los conductores 1 a 20 de ms-conductores; los ultimos 5 quedan libres.
 * Los primeros 4 tienen la misma patente, modelo y capacidad que en ms-conductores y en la app.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DataInitializer {

    private static final List<Vehiculo> VEHICULOS = List.of(
            vehiculo("KDRT-42", "Hyundai", "H-1", 2021, "Blanco", 8, 1L),
            vehiculo("PLZK-07", "Kia", "Carnival", 2022, "Negro", 7, 2L),
            vehiculo("LRWP-18", "Toyota", "Hiace", 2020, "Plata", 10, 3L),
            vehiculo("SDGH-33", "Hyundai", "Staria", 2023, "Gris", 8, 4L),
            vehiculo("BCDF-51", "Toyota", "Yaris", 2021, "Blanco", 4, 5L),
            vehiculo("CFGH-64", "Hyundai", "Accent", 2019, "Azul", 4, 6L),
            vehiculo("DGHJ-29", "Kia", "Sportage", 2022, "Negro", 4, 7L),
            vehiculo("FHJK-85", "Peugeot", "Traveller", 2023, "Gris", 8, 8L),
            vehiculo("GJKL-10", "Nissan", "Versa", 2020, "Plata", 4, 9L),
            vehiculo("HKLP-37", "Mercedes-Benz", "Sprinter", 2021, "Blanco", 10, 10L),
            vehiculo("JLPR-92", "Mazda", "CX-5", 2022, "Azul", 4, 11L),
            vehiculo("KPRS-46", "Ford", "Transit", 2019, "Blanco", 10, 12L),
            vehiculo("LRST-73", "Chevrolet", "Captiva", 2023, "Gris", 6, 13L),
            vehiculo("PSTV-05", "Suzuki", "Swift", 2020, "Azul", 4, 14L),
            vehiculo("RTVW-58", "Toyota", "RAV4", 2021, "Plata", 4, 15L),
            vehiculo("SVWX-21", "Renault", "Master", 2018, "Blanco", 9, 16L),
            vehiculo("TWXY-66", "Kia", "Morning", 2022, "Negro", 4, 17L),
            vehiculo("VXYZ-14", "Hyundai", "Tucson", 2023, "Gris", 5, 18L),
            vehiculo("WYZB-80", "Nissan", "X-Trail", 2021, "Negro", 6, 19L),
            vehiculo("XZBC-39", "Hyundai", "H-1", 2020, "Plata", 8, 20L),
            vehiculo("YBCD-97", "Maxus", "V80", 2019, "Blanco", 10, null),
            vehiculo("ZCDF-02", "Peugeot", "Expert", 2022, "Gris", 8, null),
            vehiculo("BDGJ-75", "Toyota", "Hiace", 2023, "Blanco", 10, null),
            vehiculo("CGKP-43", "Kia", "Carnival", 2021, "Negro", 7, null),
            vehiculo("DHLR-68", "Mazda", "3", 2020, "Azul", 4, null)
    );

    private static Vehiculo vehiculo(
            String patente, String marca, String modelo, int anio, String color, int capacidad, Long idConductor
    ) {
        return new Vehiculo(null, patente, marca, modelo, anio, color, capacidad,
                VehiculoService.generarCodigoQr(patente), idConductor, true, null);

    }

    @Bean
    CommandLineRunner cargarVehiculos(VehiculoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.saveAll(VEHICULOS);
            log.info(">>> {} vehiculos sinteticos cargados", repository.count());
        };
    }
}
