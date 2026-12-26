package com.belmonte.ms_vehiculos.exception;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    //400 - errores de validacion del RequestDTO
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex
                .getBindingResult()
                .getFieldErrors()
                .forEach(error -> errores.put(
                        error.getField(),
                        error.getDefaultMessage()
                ));
        return ResponseEntity.badRequest().body(errores);
    }

    //400 - JSON mal formado
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleJsonInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(mensaje("El cuerpo de la peticion no es valido"));
    }

    //401 - la peticion llego sin los datos del usuario
    @ExceptionHandler(SesionRequeridaException.class)
    public ResponseEntity<Map<String, String>> handleSesionRequerida(SesionRequeridaException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(mensaje(ex.getMessage()));
    }

    //403 - la accion es solo del administrador, o el vehiculo es de otro conductor
    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Map<String, String>> handleAccesoDenegado(AccesoDenegadoException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(mensaje(ex.getMessage()));
    }

    //404 - vehiculo no encontrado (tambien cuando el QR no corresponde a un vehiculo activo)
    @ExceptionHandler(VehiculoNoEncontradoException.class)
    public ResponseEntity<Map<String, String>> handleNoEncontrado(VehiculoNoEncontradoException ex) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(mensaje(ex.getMessage()));
    }

    //409 - patente repetida
    @ExceptionHandler(DatoDuplicadoException.class)
    public ResponseEntity<Map<String, String>> handleDuplicado(DatoDuplicadoException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(mensaje(ex.getMessage()));
    }

    //409 - la asignacion no es posible en el estado actual
    @ExceptionHandler(AsignacionInvalidaException.class)
    public ResponseEntity<Map<String, String>> handleAsignacionInvalida(AsignacionInvalidaException ex) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(mensaje(ex.getMessage()));
    }

    //409 - dos peticiones a la vez: la segunda choca con un UNIQUE o con @Version,
    //o MySQL la corta por un bloqueo mutuo (deadlock)
    @ExceptionHandler({DataIntegrityViolationException.class, ConcurrencyFailureException.class})
    public ResponseEntity<Map<String, String>> handleCambioSimultaneo() {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(mensaje("Alguien hizo un cambio al mismo tiempo, o la patente o el conductor ya estan en uso. "
                        + "Actualiza la lista de vehiculos antes de reintentar"));
    }

    //400 - conductor inexistente o inactivo
    @ExceptionHandler(ReferenciaInvalidaException.class)
    public ResponseEntity<Map<String, String>> handleReferenciaInvalida(ReferenciaInvalidaException ex) {
        return ResponseEntity.badRequest().body(mensaje(ex.getMessage()));
    }

    //503 - otro microservicio caido
    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<Map<String, String>> handleServicioNoDisponible(ServicioNoDisponibleException ex) {
        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(mensaje(ex.getMessage()));
    }

    private Map<String, String> mensaje(String texto) {
        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", texto);
        return error;
    }
}
