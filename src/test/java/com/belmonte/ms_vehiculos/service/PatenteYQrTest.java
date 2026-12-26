package com.belmonte.ms_vehiculos.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class PatenteYQrTest {

    @ParameterizedTest(name = "\"{0}\" se guarda como {1}")
    @CsvSource({
            "kdrt42, KDRT-42",
            "KDRT 42, KDRT-42",
            "KDRT-42, KDRT-42",
            "ab1234, AB-1234"
    })
    void normalizaLaPatente(String escrita, String guardada) {
        assertEquals(guardada, VehiculoService.normalizarPatente(escrita));
    }

    @Test
    @DisplayName("El QR lleva la patente y 16 caracteres al azar, distintos cada vez")
    void generaUnQrDistintoCadaVez() {
        String uno = VehiculoService.generarCodigoQr("KDRT-42");
        String otro = VehiculoService.generarCodigoQr("KDRT-42");

        assertTrue(uno.matches("BELMONTE:KDRT-42:[0-9A-F]{16}"), uno);
        assertNotEquals(uno, otro);
    }
}
