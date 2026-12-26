package com.belmonte.ms_vehiculos.exception;

//la peticion no paso por el api-gateway: no trae los datos del usuario
public class SesionRequeridaException extends RuntimeException {

    public SesionRequeridaException() {
        super("No autenticado: falta la sesion del usuario");
    }
}

