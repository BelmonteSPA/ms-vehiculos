package com.belmonte.ms_vehiculos.exception;

//el conductor no existe o esta inactivo en ms-conductores
public class ReferenciaInvalidaException extends RuntimeException {

    public ReferenciaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
