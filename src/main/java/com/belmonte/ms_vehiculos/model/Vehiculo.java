package com.belmonte.ms_vehiculos.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "vehiculos")
public class Vehiculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vehiculo")
    private Long idVehiculo;

    //formato chileno con guion: KDRT-42 (actual) o AB-1234 (antiguo)
    @Column(nullable = false, unique = true, length = 10)
    private String patente;

    @Column(nullable = false, length = 50)
    private String marca;

    @Column(nullable = false, length = 50)
    private String modelo;

    @Column(nullable = false)
    private int anio;

    @Column(nullable = false, length = 30)
    private String color;

    @Column(name = "capacidad_pasajeros", nullable = false)
    private int capacidadPasajeros;

    //texto del QR pegado dentro del vehiculo: "BELMONTE:" + patente + 16 caracteres al azar (lo genera el servicio)
    //null = sin QR vigente, el administrador debe generar uno
    @Column(name = "codigo_qr", unique = true, length = 40)

    private String codigoQr;

    //conductor asignado en ms-conductores; null si el vehiculo esta libre (no hay FK: bases separadas)
    @Column(name = "id_conductor")
    private Long idConductor;

    @Column(nullable = false)
    private boolean activo = true;

    //lo maneja Hibernate: sube en cada cambio y, si otra persona guardo antes, rechaza el nuestro
    @Version
    @Column(nullable = false)
    private Long version;

}
