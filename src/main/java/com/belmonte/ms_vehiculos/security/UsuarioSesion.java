package com.belmonte.ms_vehiculos.security;

import com.belmonte.ms_vehiculos.exception.AccesoDenegadoException;

//Usuario que hace la peticion, segun las cabeceras que pone el api-gateway despues de validar el token.
//idReferencia: id del pasajero o conductor en su microservicio (null para el administrador)
public record UsuarioSesion(String rol, Long idReferencia) {

    public boolean esAdmin() {
        return "ADMIN".equals(rol);
    }

    public void exigirAdmin() {
        if (!esAdmin()) {
            throw new AccesoDenegadoException();
        }
    }

    //El QR esta pegado dentro del vehiculo y es para el pasajero que va a bordo
    public void exigirPasajero() {
        if (!esAdmin() && !"PASAJERO".equals(rol)) {
            throw new AccesoDenegadoException();
        }
    }

    //El administrador ve cualquier vehiculo; un conductor, solo el que maneja.
    //Se compara tambien el rol: el pasajero 1 y el conductor 1 son personas distintas
    public void exigirConductor(Long idConductor) {
        boolean esElMismo = "CONDUCTOR".equals(rol) && idConductor.equals(idReferencia);
        if (!esAdmin() && !esElMismo) {
            throw new AccesoDenegadoException();
        }
    }
}
