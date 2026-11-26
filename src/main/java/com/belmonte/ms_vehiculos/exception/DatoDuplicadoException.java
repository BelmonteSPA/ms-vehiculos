package com.belmonte.ms_vehiculos.exception;

//patente repetida
public class DatoDuplicadoException extends RuntimeException {

    public DatoDuplicadoException(String campo, String valor) {
        super("Ya existe un vehiculo registrado con " + campo + ": " + valor);
    }
}
