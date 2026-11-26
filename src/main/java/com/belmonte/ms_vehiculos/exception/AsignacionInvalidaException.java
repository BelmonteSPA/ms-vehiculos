package com.belmonte.ms_vehiculos.exception;

//la asignacion no es posible por el estado actual (vehiculo inactivo, conductor con otro vehiculo, etc.)
public class AsignacionInvalidaException extends RuntimeException {

    public AsignacionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
