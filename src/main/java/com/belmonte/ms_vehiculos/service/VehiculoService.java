package com.belmonte.ms_vehiculos.service;

import com.belmonte.ms_vehiculos.client.ConductorClient;
import com.belmonte.ms_vehiculos.dto.*;
import com.belmonte.ms_vehiculos.exception.*;
import com.belmonte.ms_vehiculos.model.Vehiculo;
import com.belmonte.ms_vehiculos.repository.VehiculoRepository;
import com.belmonte.ms_vehiculos.security.UsuarioSesion;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class VehiculoService {

    //prefijo del texto que va en el QR de cada vehiculo
    public static final String PREFIJO_QR = "BELMONTE:";

    private static final String CONDUCTOR_NO_HABILITADO =
            "Vehiculo verificado, pero su conductor no esta habilitado. Avisa a Belmonte";

    //SecureRandom y no Random: los valores de Random se pueden predecir
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final VehiculoRepository vehiculoRepository;
    private final ConductorClient conductorClient;

    @Autowired
    public VehiculoService(VehiculoRepository vehiculoRepository, ConductorClient conductorClient) {
        this.vehiculoRepository = vehiculoRepository;
        this.conductorClient = conductorClient;
    }

    //***Utilidades***
    //"kdrt42", "KDRT 42" o "KDRT-42" -> "KDRT-42"; "ab1234" -> "AB-1234"
    public static String normalizarPatente(String patente) {
        String limpia = patente.trim().toUpperCase().replace(" ", "").replace("-", "");
        //si no tiene el largo de una patente se devuelve tal cual (la busqueda simplemente no encontrara nada)
        if (limpia.length() != 6) {
            return limpia;
        }
        int corte = Character.isDigit(limpia.charAt(2)) ? 2 : 4;
        return limpia.substring(0, corte) + "-" + limpia.substring(corte);
    }

    //"KDRT-42" -> "BELMONTE:KDRT-42:9F3A61C2D07B4E58"
    //El QR esta pegado dentro del vehiculo, pero la patente se ve desde la calle: sin los 16 caracteres
    //al azar, cualquiera podria armar el codigo sin haberse subido
    public static String generarCodigoQr(String patente) {
        byte[] azar = new byte[8];
        ALEATORIO.nextBytes(azar);
        return PREFIJO_QR + patente + ":" + HexFormat.of().withUpperCase().formatHex(azar);
    }

    //Mapeo Entidad -> ResponseDTO
    private VehiculoResponseDTO mapToDTO(Vehiculo v) {
        return new VehiculoResponseDTO(
                v.getIdVehiculo(),
                v.getPatente(),
                v.getMarca(),
                v.getModelo(),
                v.getAnio(),
                v.getColor(),
                v.getCapacidadPasajeros(),
                v.getCodigoQr(),
                v.getIdConductor(),
                v.isActivo()
        );
    }

    private List<VehiculoResponseDTO> mapToList(List<Vehiculo> lista) {
        return lista
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private Vehiculo buscarOFallar(Long id) {
        return vehiculoRepository
                .findById(id)
                .orElseThrow(() -> new VehiculoNoEncontradoException("No existe un vehiculo con ID: " + id));
    }

    //***Consulta a ms-conductores (Feign)***
    private ConductorDTO obtenerConductor(Long idConductor) {
        try {
            return conductorClient.buscarPorId(idConductor);
        } catch (FeignException.NotFound e) {
            throw new ReferenciaInvalidaException("El conductor con ID: " + idConductor + " no existe");
        } catch (FeignException e) {
            log.error(">>> Error al consultar ms-conductores: {}", e.getMessage());
            throw new ServicioNoDisponibleException("ms-conductores");
        }
    }

    //***CRUD (ADMINISTRADOR)***
    //GET /vehiculos
    public List<VehiculoResponseDTO> mostrarVehiculos() {
        return mapToList(vehiculoRepository.findAll());
    }

    //GET /vehiculos/activos
    public List<VehiculoResponseDTO> mostrarActivos() {
        return mapToList(vehiculoRepository.findByActivoTrue());
    }

    //GET /vehiculos/libres
    public List<VehiculoResponseDTO> mostrarLibres() {
        return mapToList(vehiculoRepository.findByActivoTrueAndIdConductorIsNull());
    }

    //GET /vehiculos/id
    public VehiculoResponseDTO mostrarPorId(Long id) {
        return mapToDTO(buscarOFallar(id));
    }

    //GET /vehiculos/patente/{patente}
    public VehiculoResponseDTO mostrarPorPatente(String patente) {
        String normalizada = normalizarPatente(patente);
        return vehiculoRepository
                .findByPatente(normalizada)
                .map(this::mapToDTO)
                .orElseThrow(() -> new VehiculoNoEncontradoException("No existe un vehiculo con patente: " + normalizada));
    }

    //POST /vehiculos  (nace activo, sin conductor y con su codigo QR)
    public VehiculoResponseDTO save(VehiculoRequestDTO dto) {
        String patente = normalizarPatente(dto.getPatente());
        if (vehiculoRepository.existsByPatente(patente)) {
            throw new DatoDuplicadoException("patente", patente);
        }
        Vehiculo nuevo = new Vehiculo(
                null,
                patente,
                dto.getMarca().trim(),
                dto.getModelo().trim(),
                dto.getAnio(),
                dto.getColor().trim(),
                dto.getCapacidadPasajeros(),
                generarCodigoQr(patente),
                null,
                true,
                null
        );
        Vehiculo guardado = vehiculoRepository.save(nuevo);
        log.info(">>> Vehiculo {} registrado ({})", guardado.getIdVehiculo(), guardado.getPatente());
        return mapToDTO(guardado);
    }

    //PUT /vehiculos/id  (preserva conductor y estado; si cambia la patente, cambia tambien el QR)
    public VehiculoResponseDTO editar(Long id, VehiculoRequestDTO dto) {
        Vehiculo vehiculo = buscarOFallar(id);
        String patente = normalizarPatente(dto.getPatente());
        if (vehiculoRepository.existsByPatenteAndIdVehiculoNot(patente, id)) {
            throw new DatoDuplicadoException("patente", patente);
        }
        //si la patente es la misma se conserva el QR: el que ya esta pegado en el vehiculo sigue sirviendo
        if (!patente.equals(vehiculo.getPatente())) {
            vehiculo.setPatente(patente);
            vehiculo.setCodigoQr(generarCodigoQr(patente));
        }
        vehiculo.setMarca(dto.getMarca().trim());
        vehiculo.setModelo(dto.getModelo().trim());
        vehiculo.setAnio(dto.getAnio());
        vehiculo.setColor(dto.getColor().trim());
        vehiculo.setCapacidadPasajeros(dto.getCapacidadPasajeros());
        return mapToDTO(vehiculoRepository.save(vehiculo));
    }

    //DELETE /vehiculos/id
    public void borrar(Long id) {
        buscarOFallar(id);
        vehiculoRepository.deleteById(id);
    }

    //PATCH /vehiculos/id/estado  (al desactivar se libera el conductor)
    //recibe el valor final: desactivar dos veces lo deja desactivado, no lo vuelve a activar
    public VehiculoResponseDTO cambiarEstado(Long id, boolean activo) {
        Vehiculo vehiculo = buscarOFallar(id);
        vehiculo.setActivo(activo);
        if (!activo) {

            vehiculo.setIdConductor(null);
        }
        return mapToDTO(vehiculoRepository.save(vehiculo));
    }

    //PATCH /vehiculos/id/qr  (el QR anterior deja de funcionar; hay que imprimir y pegar el nuevo)
    public VehiculoResponseDTO renovarQr(Long id) {
        Vehiculo vehiculo = buscarOFallar(id);
        vehiculo.setCodigoQr(generarCodigoQr(vehiculo.getPatente()));
        log.info(">>> QR del vehiculo {} renovado", vehiculo.getPatente());
        return mapToDTO(vehiculoRepository.save(vehiculo));
    }

    //***ASIGNACION DE CONDUCTOR***
    //PUT /vehiculos/id/conductor  body: {"idConductor": 1}
    public VehiculoResponseDTO asignarConductor(Long id, AsignarConductorDTO dto) {
        Vehiculo vehiculo = buscarOFallar(id);
        if (!vehiculo.isActivo()) {
            throw new AsignacionInvalidaException("No se puede asignar un conductor a un vehiculo inactivo");
        }

        //un conductor maneja un solo vehiculo activo a la vez
        vehiculoRepository.findByIdConductorAndActivoTrue(dto.getIdConductor())
                .filter(otro -> !otro.getIdVehiculo().equals(id))
                .ifPresent(otro -> {
                    throw new AsignacionInvalidaException(
                            "El conductor con ID: " + dto.getIdConductor() + " ya tiene asignado el vehiculo " + otro.getPatente());
                });

        ConductorDTO conductor = obtenerConductor(dto.getIdConductor());
        if (!conductor.isActivo()) {
            throw new ReferenciaInvalidaException("El conductor con ID: " + dto.getIdConductor() + " esta inactivo");
        }

        vehiculo.setIdConductor(dto.getIdConductor());
        log.info(">>> Vehiculo {} asignado al conductor {}", vehiculo.getPatente(), dto.getIdConductor());
        return mapToDTO(vehiculoRepository.save(vehiculo));
    }

    //PATCH /vehiculos/id/liberar  (deja el vehiculo sin conductor)
    public VehiculoResponseDTO liberar(Long id) {
        Vehiculo vehiculo = buscarOFallar(id);
        vehiculo.setIdConductor(null);
        return mapToDTO(vehiculoRepository.save(vehiculo));
    }

    //GET /vehiculos/conductor/{idConductor}  (vehiculo que maneja hoy un conductor)
    public VehiculoResponseDTO mostrarPorConductor(Long idConductor) {
        return vehiculoRepository
                .findByIdConductorAndActivoTrue(idConductor)
                .map(this::mapToDTO)
                .orElseThrow(() -> new VehiculoNoEncontradoException(
                        "El conductor con ID: " + idConductor + " no tiene un vehiculo asignado"));
    }

    //***VERIFICACION POR QR (PASAJERO)***
    //GET /vehiculos/qr?codigo=BELMONTE:KDRT-42:9F3A61C2D07B4E58
    public VerificacionQrDTO verificarQr(String codigo, UsuarioSesion usuario) {
        Vehiculo vehiculo = vehiculoRepository
                .findByCodigoQr(codigo.trim().toUpperCase())
                .filter(Vehiculo::isActivo)
                .orElseThrow(() -> {
                    //muchas lineas seguidas del mismo usuario = alguien esta probando codigos
                    log.warn(">>> QR no valido consultado por {} {}", usuario.rol(), usuario.idReferencia());
                    return new VehiculoNoEncontradoException("Este QR no pertenece a un vehiculo activo de Belmonte");
                });

        VerificacionQrDTO respuesta = new VerificacionQrDTO(
                vehiculo.getPatente(),
                vehiculo.getMarca(),
                vehiculo.getModelo(),
                vehiculo.getColor(),
                vehiculo.getCapacidadPasajeros(),
                null, null, null,
                "Vehiculo verificado, sin conductor asignado en este momento"
        );
        if (vehiculo.getIdConductor() == null) {
            return respuesta;
        }

        //si ms-conductores no responde se devuelve igual el vehiculo, el pasajero puede comprobar la patente
        try {
            ConductorDTO conductor = conductorClient.buscarPorId(vehiculo.getIdConductor());
            //un conductor desactivado no se puede dar por verificado
            if (!conductor.isActivo()) {
                respuesta.setMensaje(CONDUCTOR_NO_HABILITADO);
                return respuesta;
            }
            respuesta.setIdConductor(conductor.getId());
            respuesta.setNombreConductor(conductor.getNombre());
            respuesta.setTelefonoConductor(conductor.getTelefono());
            respuesta.setMensaje("Vehiculo y conductor verificados");
        } catch (FeignException.NotFound e) {
            respuesta.setMensaje(CONDUCTOR_NO_HABILITADO);
        } catch (FeignException e) {
            log.error(">>> No se pudo obtener el conductor {}: {}", vehiculo.getIdConductor(), e.getMessage());
            respuesta.setIdConductor(vehiculo.getIdConductor());
            respuesta.setMensaje("Vehiculo verificado; no fue posible obtener los datos del conductor");
        }
        return respuesta;
    }
}
