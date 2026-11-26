package com.belmonte.ms_vehiculos.client;

import com.belmonte.ms_vehiculos.dto.ConductorDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

//Con Eureka activo, "clients.conductores.url" se deja vacio y se resuelve por el nombre ms-conductores
@FeignClient(name = "ms-conductores", url = "${clients.conductores.url:}")
public interface ConductorClient {

    //datos del conductor (404 si no existe)
    @GetMapping("/api/v1/conductores/{id}")
    ConductorDTO buscarPorId(@PathVariable("id") Long id);
}
