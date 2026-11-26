package com.belmonte.ms_vehiculos.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehiculoResponseDTO {

    private Long id;
    private String patente;
    private String marca;
    private String modelo;
    private int anio;
    private String color;
    private int capacidadPasajeros;
    private String codigoQr;
    private Long idConductor;
    private boolean activo;
}
