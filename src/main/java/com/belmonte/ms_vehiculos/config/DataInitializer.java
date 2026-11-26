package com.belmonte.ms_vehiculos.config;

import com.belmonte.ms_vehiculos.model.Vehiculo;
import com.belmonte.ms_vehiculos.repository.VehiculoRepository;
import com.belmonte.ms_vehiculos.service.VehiculoService;
import lombok.extern.slf4j.Slf4j;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Carga vehiculos 100% sinteticos (el anexo prohibe usar datos reales).
 * Solo corre en el perfil "dev" y unicamente si la tabla esta vacia.
 * Los primeros 4 usan las mismas patentes que los datos de prueba de la app, para que los QR de prueba
 * (BELMONTE:KDRT-42, etc.) funcionen igual. Los vehiculos 1..20 se asignan a los conductores 1..20
 * de ms-conductores; se agregan 5 vehiculos libres.
 */
@Slf4j
@Configuration
@Profile("dev")
public class DataInitializer {

    private static final int TOTAL_ASIGNADOS = 20;
    private static final int TOTAL_LIBRES = 5;

    private record Modelo(String marca, String modelo, int capacidad) {}

    private static final List<Modelo> MODELOS = List.of(
            new Modelo("Hyundai", "H-1", 11),
            new Modelo("Kia", "Carnival", 7),
            new Modelo("Toyota", "Hiace", 12),
            new Modelo("Hyundai", "Staria", 9),
            new Modelo("Mercedes-Benz", "Sprinter", 15),
            new Modelo("Peugeot", "Expert", 8),
            new Modelo("Ford", "Transit", 12),
            new Modelo("Maxus", "V80", 11)
    );

    private static final List<String> COLORES = List.of("Blanco", "Negro", "Gris", "Plata", "Azul");

    //patentes de los datos de prueba de la app Android
    private static final List<String> PATENTES_APP = List.of("KDRT-42", "PLZK-07", "LRWP-18", "SDGH-33");

    @Bean
    CommandLineRunner cargarVehiculos(VehiculoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }

            Faker faker = new Faker(Locale.forLanguageTag("es"));
            Set<String> usadas = new HashSet<>(PATENTES_APP);
            List<Vehiculo> vehiculos = new ArrayList<>();

            for (int i = 0; i < TOTAL_ASIGNADOS + TOTAL_LIBRES; i++) {
                String patente;
                if (i < PATENTES_APP.size()) {
                    patente = PATENTES_APP.get(i);
                } else {
                    //formato actual chileno: 4 consonantes y 2 numeros (sin repetir)
                    do {
                        patente = VehiculoService.normalizarPatente(faker.regexify("[BCDFGHJKLPRSTVWXYZ]{4}[0-9]{2}"));
                    } while (!usadas.add(patente));
                }

                Modelo m = MODELOS.get(i < PATENTES_APP.size() ? i : faker.number().numberBetween(0, MODELOS.size()));
                Long idConductor = i < TOTAL_ASIGNADOS ? (long) (i + 1) : null;

                vehiculos.add(new Vehiculo(
                        null,
                        patente,
                        m.marca(),
                        m.modelo(),
                        faker.number().numberBetween(2018, 2026),
                        COLORES.get(faker.number().numberBetween(0, COLORES.size())),
                        m.capacidad(),
                        VehiculoService.PREFIJO_QR + patente,
                        idConductor,
                        true
                ));
            }
            repository.saveAll(vehiculos);
            log.info(">>> {} vehiculos sinteticos cargados", repository.count());
        };
    }
}
