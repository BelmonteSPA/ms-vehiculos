# Belmonte SpA - Microservicio de Vehículos (ms-vehiculos)

Administra la flota de vehículos, qué conductor maneja cada uno y la **verificación por código QR**: cada
vehículo lleva pegado un QR con el texto `BELMONTE:<patente>`; el pasajero lo escanea con la app y este
servicio responde con los datos del vehículo y de su conductor.

Para asignar un conductor y para la verificación del QR consulta a `ms-conductores` con OpenFeign.

## Tecnologías

- Java 25 / Spring Boot 4.0.6
- MySQL (Laragon) + Spring Data JPA, migraciones con Flyway
- Spring Cloud OpenFeign y cliente Eureka (desactivado por ahora)
- Datafaker para datos sintéticos (el anexo prohíbe datos reales)

## Puerto

`http://localhost:8087`

## Reglas de negocio

- La patente es única y se guarda con formato `ABCD-12` o `AB-1234` (acepta `abcd12`, `ABCD 12`, etc.).
- El código QR se genera solo: `BELMONTE:` + patente (si cambia la patente, cambia el QR).
- Un conductor maneja **un solo vehículo activo** a la vez.
- No se asigna conductor a un vehículo inactivo; al desactivar un vehículo se libera su conductor.
- Si `ms-conductores` no responde al verificar un QR, igual se devuelven los datos del vehículo.

## Endpoints (`/api/v1/vehiculos`)

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/` | Administrador | Lista todos los vehículos |
| GET | `/activos` | Administrador | Vehículos activos |
| GET | `/libres` | Administrador | Activos y sin conductor |
| GET | `/{id}` | Administrador | Detalle (404 si no existe) |
| GET | `/patente/{patente}` | Administrador | Busca por patente |
| POST | `/` | Administrador | Registra un vehículo (409 si la patente existe) |
| PUT | `/{id}` | Administrador | Edita (preserva conductor y estado) |
| DELETE | `/{id}` | Administrador | Elimina |
| PATCH | `/{id}/estado` | Administrador | Activo ⇄ inactivo |
| PUT | `/{id}/conductor` | Administrador | Asigna conductor `{"idConductor": 1}` (valida en ms-conductores) |
| PATCH | `/{id}/liberar` | Administrador | Quita el conductor |
| GET | `/conductor/{idConductor}` | Conductor | Vehículo que maneja |
| GET | `/qr?codigo=BELMONTE:KDRT-42` | Pasajero | Verifica el QR: vehículo + conductor |

Ejemplo de `POST`:

```json
{
  "patente": "KDRT-42",
  "marca": "Hyundai",
  "modelo": "H-1",
  "anio": 2023,
  "color": "Blanco",
  "capacidadPasajeros": 11
}
```

Respuesta de `GET /qr?codigo=BELMONTE:KDRT-42`:

```json
{
  "patente": "KDRT-42",
  "marca": "Hyundai",
  "modelo": "H-1",
  "color": "Blanco",
  "capacidadPasajeros": 11,
  "idConductor": 1,
  "nombreConductor": "Juan Pérez",
  "telefonoConductor": "+56 9 5555 2001",
  "mensaje": "Vehiculo y conductor verificados"
}
```

## Errores

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos o conductor inexistente/inactivo |
| 404 | Vehículo no encontrado o QR que no es de un vehículo activo |
| 409 | Patente repetida, vehículo inactivo o conductor que ya tiene otro vehículo |
| 503 | `ms-conductores` no responde (al asignar) |

## Ejecutar

1. Iniciar MySQL en Laragon (la base `db_vehiculos` se crea sola) y, para asignar conductores, `ms-conductores` (8083).
2. `mvn spring-boot:run` (perfil `dev`: carga 25 vehículos de prueba si la tabla está vacía).

Variables opcionales: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `MS_CONDUCTORES_URL`.
