package com.belmonte.ms_vehiculos;

import com.belmonte.ms_vehiculos.client.ConductorClient;
import com.belmonte.ms_vehiculos.dto.ConductorDTO;
import com.belmonte.ms_vehiculos.model.Vehiculo;
import com.belmonte.ms_vehiculos.repository.VehiculoRepository;
import com.belmonte.ms_vehiculos.service.VehiculoService;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

//Prueba la API completa (controlador, servicio y base de datos) con las cabeceras que pone el gateway.
//ms-conductores se reemplaza por un doble (@MockitoBean): cada prueba decide que responde
@SpringBootTest
@AutoConfigureMockMvc
class VehiculoApiTest {
    private static final String URL = "/api/v1/vehiculos";

    private static final String JSON_KDRT_42 = """
            {"patente": "kdrt42", "marca": "Hyundai", "modelo": "H-1", "anio": 2021,
             "color": "Rojo", "capacidadPasajeros": 8}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VehiculoRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private ConductorClient conductorClient;

    private Vehiculo delConductor1;
    private Vehiculo libre;

    @BeforeEach
    void cargarDatos() {
        repository.deleteAll();
        delConductor1 = guardar("KDRT-42", 1L);
        libre = guardar("PLZK-07", null);
        when(conductorClient.buscarPorId(1L)).thenReturn(new ConductorDTO(1L, "Juan", "+56 9 5555 2001", true));
        when(conductorClient.buscarPorId(2L)).thenReturn(new ConductorDTO(2L, "Pedro", "+56 9 5555 2002", true));
    }

    private Vehiculo guardar(String patente, Long idConductor) {
        return repository.save(new Vehiculo(null, patente, "Hyundai", "H-1", 2021, "Blanco", 8,
                VehiculoService.generarCodigoQr(patente), idConductor, true, null));
    }

    private Vehiculo recargar(Vehiculo vehiculo) {
        return repository.findById(vehiculo.getIdVehiculo()).orElseThrow();
    }

    private MockHttpServletRequestBuilder como(String rol, Integer idReferencia, MockHttpServletRequestBuilder peticion) {
        peticion.header("X-User-Rol", rol);
        if (idReferencia != null) {
            peticion.header("X-User-Ref", idReferencia);
        }
        return peticion;
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder peticion) {
        return como("ADMIN", null, peticion);
    }

    private MockHttpServletRequestBuilder escanear(String codigo) {
        return como("PASAJERO", 7, get(URL + "/qr").param("codigo", codigo));
    }

    private MockHttpServletRequestBuilder asignar(Vehiculo vehiculo, long idConductor) {
        return admin(put(URL + "/" + vehiculo.getIdVehiculo() + "/conductor"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idConductor\": " + idConductor + "}");
    }

    //---------- Quien puede hacer que ----------

    @ParameterizedTest(name = "{0} {1} es solo del administrador")
    @CsvSource({
            "GET, ''", "GET, /activos", "GET, /libres", "GET, /1", "GET, /patente/KDRT-42",
            "POST, ''", "PUT, /1", "DELETE, /1", "PATCH, /1/estado", "PATCH, /1/qr",
            "PUT, /1/conductor", "PATCH, /1/liberar"
    })
    void soloAdministrador(String metodo, String ruta) throws Exception {
        //cuerpo valido para cualquiera de las rutas: asi el rechazo es por el rol y no por los datos
        String json = JSON_KDRT_42.replace("}", ", \"idConductor\": 1, \"activo\": false}");
        for (String rol : new String[]{"PASAJERO", "CONDUCTOR"}) {
            mockMvc.perform(como(rol, 1, request(HttpMethod.valueOf(metodo), URL + ruta))
                            .contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isForbidden());
        }
        assertEquals(2, repository.count());
    }

    @Test
    @DisplayName("El conductor ve su vehiculo, pero no el de otro")
    void vehiculoDelConductor() throws Exception {
        String ruta = URL + "/conductor/1";
        mockMvc.perform(como("CONDUCTOR", 1, get(ruta)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patente").value("KDRT-42"));
        mockMvc.perform(como("CONDUCTOR", 2, get(ruta))).andExpect(status().isForbidden());
        //mismo id, distinto rol
        mockMvc.perform(como("PASAJERO", 1, get(ruta))).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("401 si la peticion no trae los datos del usuario")
    void sinSesion() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(URL + "/conductor/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(URL + "/qr").param("codigo", delConductor1.getCodigoQr())).andExpect(status().isUnauthorized());
    }

    //---------- QR ----------

    @Test
    @DisplayName("El QR real muestra el vehiculo y su conductor")
    void qrReal() throws Exception {
        mockMvc.perform(escanear(delConductor1.getCodigoQr()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patente").value("KDRT-42"))
                .andExpect(jsonPath("$.nombreConductor").value("Juan"));
    }

    @Test
    @DisplayName("El QR es para el pasajero: un conductor no puede consultarlo")
    void qrSoloPasajero() throws Exception {
        mockMvc.perform(como("CONDUCTOR", 2, get(URL + "/qr").param("codigo", delConductor1.getCodigoQr())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("404 con un QR armado solo con la patente")
    void qrFalsificado() throws Exception {
        mockMvc.perform(escanear("BELMONTE:KDRT-42")).andExpect(status().isNotFound());
        mockMvc.perform(escanear("BELMONTE:KDRT-42:0000000000000000")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un conductor desactivado no aparece como verificado")
    void qrConConductorDesactivado() throws Exception {
        when(conductorClient.buscarPorId(1L)).thenReturn(new ConductorDTO(1L, "Juan", "+56 9 5555 2001", false));

        mockMvc.perform(escanear(delConductor1.getCodigoQr()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreConductor").isEmpty())
                .andExpect(jsonPath("$.telefonoConductor").isEmpty())
                .andExpect(jsonPath("$.mensaje").value(containsString("no esta habilitado")));
    }

    @Test
    @DisplayName("Si ms-conductores no responde, igual se muestra el vehiculo")
    void qrConConductoresCaido() throws Exception {
        when(conductorClient.buscarPorId(1L)).thenThrow(mock(FeignException.class));

        mockMvc.perform(escanear(delConductor1.getCodigoQr()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patente").value("KDRT-42"))
                .andExpect(jsonPath("$.nombreConductor").isEmpty());
    }

    @Test
    @DisplayName("Editar el color no cambia el QR; cambiar la patente si")
    void editarConservaElQr() throws Exception {
        String ruta = URL + "/" + delConductor1.getIdVehiculo();
        mockMvc.perform(admin(put(ruta)).contentType(MediaType.APPLICATION_JSON).content(JSON_KDRT_42))
                .andExpect(status().isOk());
        assertEquals("Rojo", recargar(delConductor1).getColor());
        assertEquals(delConductor1.getCodigoQr(), recargar(delConductor1).getCodigoQr());

        mockMvc.perform(admin(put(ruta)).contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_KDRT_42.replace("kdrt42", "ab1234")))
                .andExpect(status().isOk());
        assertTrue(recargar(delConductor1).getCodigoQr().startsWith("BELMONTE:AB-1234:"));
    }

    @Test
    @DisplayName("Al renovar el QR, el anterior deja de funcionar")
    void renovarQr() throws Exception {
        mockMvc.perform(admin(patch(URL + "/" + delConductor1.getIdVehiculo() + "/qr"))).andExpect(status().isOk());

        mockMvc.perform(escanear(delConductor1.getCodigoQr())).andExpect(status().isNotFound());
        mockMvc.perform(escanear(recargar(delConductor1).getCodigoQr())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Si renuevan el QR mientras otro administrador cambia el vehiculo, el QR antiguo no vuelve")
    void renovarQrMientrasOtroCambiaElVehiculo() throws Exception {
        //mientras esta peticion consulta a ms-conductores, "otro administrador" renueva el QR
        when(conductorClient.buscarPorId(2L)).thenAnswer(llamada -> {
            jdbc.update("UPDATE vehiculos SET codigo_qr = 'BELMONTE:PLZK-07:NUEVO', version = version + 1 WHERE id_vehiculo = ?",
                    libre.getIdVehiculo());
            return new ConductorDTO(2L, "Pedro", "+56 9 5555 2002", true);
        });

        mockMvc.perform(asignar(libre, 2)).andExpect(status().isConflict());
        assertEquals("BELMONTE:PLZK-07:NUEVO", recargar(libre).getCodigoQr());
    }

    //---------- Asignacion de conductor ----------

    @Test
    @DisplayName("Asigna un conductor libre y rechaza al que ya tiene vehiculo")
    void asignarConductor() throws Exception {
        mockMvc.perform(asignar(libre, 1)).andExpect(status().isConflict());
        mockMvc.perform(asignar(libre, 2)).andExpect(status().isOk());
        assertEquals(2L, recargar(libre).getIdConductor());
    }

    @Test
    @DisplayName("Dos asignaciones a la vez: la segunda recibe 409 y el conductor queda con un solo vehiculo")
    void asignacionSimultanea() throws Exception {
        Vehiculo otro = guardar("LRWP-18", null);
        //mientras esta peticion consulta a ms-conductores, "otra" le asigna otro vehiculo al conductor 2
        when(conductorClient.buscarPorId(2L)).thenAnswer(llamada -> {
            otro.setIdConductor(2L);
            repository.save(otro);
            return new ConductorDTO(2L, "Pedro", "+56 9 5555 2002", true);
        });

        mockMvc.perform(asignar(libre, 2)).andExpect(status().isConflict());
        assertNull(recargar(libre).getIdConductor());
    }

    @Test
    @DisplayName("400 si el conductor no existe o esta inactivo, 503 si ms-conductores no responde")
    void conductorNoValido() throws Exception {
        when(conductorClient.buscarPorId(8L)).thenThrow(mock(FeignException.NotFound.class));
        when(conductorClient.buscarPorId(9L)).thenReturn(new ConductorDTO(9L, "Ana", "+56 9 5555 2009", false));
        when(conductorClient.buscarPorId(10L)).thenThrow(mock(FeignException.class));

        mockMvc.perform(asignar(libre, 8)).andExpect(status().isBadRequest());
        mockMvc.perform(asignar(libre, 9)).andExpect(status().isBadRequest());
        mockMvc.perform(asignar(libre, 10)).andExpect(status().isServiceUnavailable());
    }

    @Test
    @DisplayName("Desactivar dos veces lo deja desactivado y sin conductor")
    void desactivarDosVeces() throws Exception {
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(admin(patch(URL + "/" + delConductor1.getIdVehiculo() + "/estado"))
                            .contentType(MediaType.APPLICATION_JSON).content("{\"activo\": false}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activo").value(false))
                    .andExpect(jsonPath("$.idConductor").isEmpty());
        }
    }

    //---------- Registro ----------

    @Test
    @DisplayName("Registra un vehiculo con su QR, y rechaza una patente repetida o mal escrita")
    void registrar() throws Exception {
        MediaType json = MediaType.APPLICATION_JSON;
        mockMvc.perform(admin(post(URL)).contentType(json).content(JSON_KDRT_42.replace("kdrt42", "ab 1234")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.patente").value("AB-1234"))
                .andExpect(jsonPath("$.codigoQr").value(startsWith("BELMONTE:AB-1234:")));
        mockMvc.perform(admin(post(URL)).contentType(json).content(JSON_KDRT_42)).andExpect(status().isConflict());
        mockMvc.perform(admin(post(URL)).contentType(json).content(JSON_KDRT_42.replace("kdrt42", "123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.patente").exists());
    }
}
