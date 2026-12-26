package com.belmonte.ms_vehiculos.exception;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException() {
        super("No tienes permisos para realizar esta accion");
    }
}
