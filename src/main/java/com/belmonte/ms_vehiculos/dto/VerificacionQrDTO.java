package com.belmonte.ms_vehiculos.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//respuesta al escanear el QR del vehiculo: lo que ve el pasajero en la app
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerificacionQrDTO {

    private String patente;
    private String marca;
    private String modelo;
    private String color;
    private int capacidadPasajeros;

    //null si el vehiculo no tiene conductor o si ms-conductores no respondio
    private Long idConductor;
    private String nombreConductor;
    private String telefonoConductor;

    //texto para mostrar en la app
    private String mensaje;
}
