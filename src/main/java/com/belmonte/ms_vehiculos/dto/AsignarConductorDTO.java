package com.belmonte.ms_vehiculos.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AsignarConductorDTO {

    @NotNull(message = "El id del conductor es obligatorio")
    @Positive(message = "El id del conductor debe ser positivo")
    private Long idConductor;
}
