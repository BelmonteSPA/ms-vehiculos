package com.belmonte.ms_vehiculos.controller;

import com.belmonte.ms_vehiculos.dto.AsignarConductorDTO;
import com.belmonte.ms_vehiculos.dto.EstadoDTO;
import com.belmonte.ms_vehiculos.dto.VehiculoRequestDTO;
import com.belmonte.ms_vehiculos.dto.VehiculoResponseDTO;
import com.belmonte.ms_vehiculos.dto.VerificacionQrDTO;
import com.belmonte.ms_vehiculos.security.UsuarioSesion;
import com.belmonte.ms_vehiculos.service.VehiculoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

//Cada metodo comprueba quien llama: el api-gateway revisa el rol y aqui se vuelve a revisar, ademas del id
@RestController
@RequestMapping("/api/v1/vehiculos")
public class VehiculoController {
    private final VehiculoService vehiculoService;

    @Autowired
    public VehiculoController(VehiculoService vehiculoService) {
        this.vehiculoService = vehiculoService;
    }

    //***CRUD (ADMINISTRADOR)***
    //GET /vehiculos
    @GetMapping
    public ResponseEntity<List<VehiculoResponseDTO>> getTodos(UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.mostrarVehiculos());
    }

    //GET /vehiculos/activos
    @GetMapping("activos")
    public ResponseEntity<List<VehiculoResponseDTO>> getActivos(UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.mostrarActivos());
    }

    //GET /vehiculos/libres  (activos y sin conductor)
    @GetMapping("libres")
    public ResponseEntity<List<VehiculoResponseDTO>> getLibres(UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.mostrarLibres());
    }

    //GET /vehiculos/id  (404 si no existe)
    @GetMapping("{id}")
    public ResponseEntity<VehiculoResponseDTO> getPorId(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.mostrarPorId(id));
    }

    //GET /vehiculos/patente/KDRT-42
    @GetMapping("patente/{patente}")
    public ResponseEntity<VehiculoResponseDTO> getPorPatente(@PathVariable String patente, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.mostrarPorPatente(patente));
    }

    //POST /vehiculos  (400 si hay errores de validacion, 409 si la patente ya existe)
    @PostMapping
    public ResponseEntity<VehiculoResponseDTO> postVehiculo(@Valid @RequestBody VehiculoRequestDTO dto, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(vehiculoService.save(dto));
    }

    //PUT /vehiculos/id  (preserva conductor y estado)
    @PutMapping("{id}")
    public ResponseEntity<VehiculoResponseDTO> putVehiculo(
            @PathVariable Long id,
            @Valid @RequestBody VehiculoRequestDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.editar(id, dto));
    }

    //DELETE /vehiculos/id
    @DeleteMapping("{id}")
    public ResponseEntity<Void> deleteVehiculo(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        vehiculoService.borrar(id);
        return ResponseEntity.noContent().build();
    }

    //PATCH /vehiculos/id/estado  body: {"activo": false}
    @PatchMapping("{id}/estado")
    public ResponseEntity<VehiculoResponseDTO> patchEstado(
            @PathVariable Long id,
            @Valid @RequestBody EstadoDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.cambiarEstado(id, dto.getActivo()));
    }


    //PATCH /vehiculos/id/qr  (genera otro QR si alguien copio el anterior)
    @PatchMapping("{id}/qr")
    public ResponseEntity<VehiculoResponseDTO> patchRenovarQr(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.renovarQr(id));
    }

    //***ASIGNACION DE CONDUCTOR***
    //PUT /vehiculos/id/conductor  body: {"idConductor": 1}  (valida contra ms-conductores)
    @PutMapping("{id}/conductor")
    public ResponseEntity<VehiculoResponseDTO> putConductor(
            @PathVariable Long id,
            @Valid @RequestBody AsignarConductorDTO dto,
            UsuarioSesion usuario
    ) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.asignarConductor(id, dto));
    }

    //PATCH /vehiculos/id/liberar  (quita el conductor)
    @PatchMapping("{id}/liberar")
    public ResponseEntity<VehiculoResponseDTO> patchLiberar(@PathVariable Long id, UsuarioSesion usuario) {
        usuario.exigirAdmin();
        return ResponseEntity.ok(vehiculoService.liberar(id));
    }

    //***CONDUCTOR***
    //GET /vehiculos/conductor/{idConductor}  (vehiculo que maneja; 403 si pregunta por otro conductor)
    @GetMapping("conductor/{idConductor}")
    public ResponseEntity<VehiculoResponseDTO> getPorConductor(@PathVariable Long idConductor, UsuarioSesion usuario) {
        usuario.exigirConductor(idConductor);
        return ResponseEntity.ok(vehiculoService.mostrarPorConductor(idConductor));
    }

    //***PASAJERO***
    //GET /vehiculos/qr?codigo=BELMONTE:KDRT-42:9F3A61C2D07B4E58  (404 si el QR no es de un vehiculo activo)
    @GetMapping("qr")
    public ResponseEntity<VerificacionQrDTO> getVerificarQr(@RequestParam String codigo, UsuarioSesion usuario) {
        usuario.exigirPasajero();
        return ResponseEntity.ok(vehiculoService.verificarQr(codigo, usuario));
    }
}
