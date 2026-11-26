package com.belmonte.ms_vehiculos.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VehiculoRequestDTO {

    //acepta KDRT42, KDRT-42, kdrt 42, AB1234 o AB-1234; el servicio la guarda como KDRT-42
    @NotBlank(message = "La patente es obligatoria")
    @Pattern(
            regexp = "^\\s*([A-Za-z]{4}[\\s-]?[0-9]{2}|[A-Za-z]{2}[\\s-]?[0-9]{4})\\s*$",
            message = "La patente debe tener el formato ABCD-12 o AB-1234"
    )
    private String patente;

    @NotBlank(message = "La marca es obligatoria")
    @Size(max = 50, message = "La marca no puede superar los 50 caracteres")
    private String marca;

    @NotBlank(message = "El modelo es obligatorio")
    @Size(max = 50, message = "El modelo no puede superar los 50 caracteres")
    private String modelo;

    @NotNull(message = "El año es obligatorio")
    @Min(value = 2000, message = "El año debe ser 2000 o posterior")
    @Max(value = 2100, message = "El año no es valido")
    private Integer anio;

    @NotBlank(message = "El color es obligatorio")
    @Size(max = 30, message = "El color no puede superar los 30 caracteres")
    private String color;

    @NotNull(message = "La capacidad de pasajeros es obligatoria")
    @Min(value = 1, message = "La capacidad minima es 1 pasajero")
    @Max(value = 20, message = "La capacidad maxima es 20 pasajeros")
    private Integer capacidadPasajeros;
}
