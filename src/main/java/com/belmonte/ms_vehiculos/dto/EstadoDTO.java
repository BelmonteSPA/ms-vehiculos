package com.belmonte.ms_vehiculos.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//true = en circulacion, false = fuera de servicio
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EstadoDTO {

    @NotNull(message = "Indica si el vehiculo queda activo (true o false)")
    private Boolean activo;
}
