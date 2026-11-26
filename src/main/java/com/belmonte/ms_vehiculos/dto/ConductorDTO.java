package com.belmonte.ms_vehiculos.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//lo que devuelve ms-conductores; solo se usan los campos que necesita este servicio
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ConductorDTO {

    private Long id;
    private String nombre;
    private String telefono;
    private boolean activo;
}
