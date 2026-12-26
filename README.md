# Belmonte SpA - Microservicio de Vehículos (ms-vehiculos)

[![CI](https://github.com/BelmonteSPA/ms-vehiculos/actions/workflows/ci.yml/badge.svg)](https://github.com/BelmonteSPA/ms-vehiculos/actions/workflows/ci.yml)

Administra la flota, qué conductor maneja cada vehículo y la **verificación por código QR**. El QR va pegado **dentro**
del vehículo: el pasajero lo escanea con la [app Android](https://github.com/BelmonteSPA/APP-Android) y ve los datos del
vehículo y de su conductor. Desde esa misma ventana, la app le permite ir al SERNAC si quiere hacer un reclamo.

Consulta a `ms-conductores` con OpenFeign para asignar un conductor y para verificar el QR.

## Tecnologías

- Java 25 / Spring Boot 4.0.6
- MySQL + Spring Data JPA, migraciones con Flyway
- Spring Cloud OpenFeign y cliente Eureka (desactivado por ahora)
- JUnit 5, MockMvc, Mockito y H2 para las pruebas

## Reglas de negocio

- La patente es única y se guarda como `ABCD-12` o `AB-1234` (acepta `abcd12`, `ABCD 12`, etc.).
- El QR se genera solo. Cambia si cambia la patente o si el administrador lo renueva.
- Si dos administradores cambian el mismo vehículo a la vez, gana el primero y el otro recibe 409 (bloqueo optimista con
  `@Version`). Así una edición no puede devolver un QR que ya se renovó.
- Un conductor maneja **un solo vehículo** a la vez. También lo garantiza la base de datos con un `UNIQUE`.
- No se asigna conductor a un vehículo inactivo. Al desactivar un vehículo se libera su conductor.
- Un conductor desactivado no aparece como verificado al escanear el QR.
- Si `ms-conductores` no responde en 3 segundos al verificar un QR, igual se devuelven los datos del vehículo.

## Endpoints (`/api/v1/vehiculos`)

Puerto: `8087`. Desde la app se llega siempre por el api-gateway (`8090`).

| Método | Ruta | Quién | Descripción |
|---|---|---|---|
| GET | `/` | Administrador | Lista todos los vehículos |
| GET | `/activos` | Administrador | Vehículos activos |
| GET | `/libres` | Administrador | Activos y sin conductor |
| GET | `/{id}` | Administrador | Detalle |
| GET | `/patente/{patente}` | Administrador | Busca por patente |
| POST | `/` | Administrador | Registra un vehículo |
| PUT | `/{id}` | Administrador | Edita (conserva conductor, estado y QR) |
| DELETE | `/{id}` | Administrador | Elimina |
| PATCH | `/{id}/estado` | Administrador | Activa o desactiva: `{"activo": false}` |
| PATCH | `/{id}/qr` | Administrador | Renueva el QR; el anterior deja de funcionar |
| PUT | `/{id}/conductor` | Administrador | Asigna conductor `{"idConductor": 1}` |
| PATCH | `/{id}/liberar` | Administrador | Quita el conductor |
| GET | `/conductor/{idConductor}` | Ese conductor o administrador | Vehículo que maneja |
| GET | `/qr?codigo=...` | Pasajero o administrador | Verifica el QR: vehículo y conductor |

Ejemplo de `POST`:

```json
{
  "patente": "KDRT-42",
  "marca": "Hyundai",
  "modelo": "H-1",
  "anio": 2021,
  "color": "Blanco",
  "capacidadPasajeros": 8
}
```

Respuesta de `GET /qr?codigo=BELMONTE:KDRT-42:9F3A61C2D07B4E58`:

```json
{
  "patente": "KDRT-42",
  "marca": "Hyundai",
  "modelo": "H-1",
  "color": "Blanco",
  "capacidadPasajeros": 8,
  "idConductor": 1,
  "nombreConductor": "Juan Pérez",
  "telefonoConductor": "+56 9 5555 2001",
  "mensaje": "Vehiculo y conductor verificados"
}
```

## Seguridad

**Solo quien va dentro del vehículo puede ver el QR.** Antes su texto era `BELMONTE:<patente>`, y la patente se ve desde
la calle: cualquiera podía armar el código sin subirse y obtener el nombre y el teléfono del conductor. Ahora termina en
16 caracteres al azar (`SecureRandom`) que solo están en el QR impreso. Si alguien lo copia, el administrador lo renueva.
Los intentos con códigos que no existen quedan en el log.

**Cada conductor ve solo su vehículo.** El api-gateway valida el JWT, descarta las cabeceras `X-User-*` que envíe el
cliente y pone las del token. Este servicio las lee y vuelve a comprobar el rol y el id en cada endpoint.

**Límites conocidos:**

- El servicio confía en esas cabeceras, así que el puerto 8087 no se debe publicar en un entorno real.
- Un QR impreso se puede fotografiar. Por eso la respuesta incluye patente, modelo y color, para compararlos con el
  vehículo que está a la vista.

## Errores

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos, o conductor inexistente o inactivo |
| 401 | La petición no trae los datos del usuario |
| 403 | La acción es de otro rol, o el vehículo es de otro conductor |
| 404 | Vehículo no encontrado, o el QR no es de un vehículo activo |
| 409 | Patente repetida, vehículo inactivo o conductor que ya tiene vehículo |
| 503 | `ms-conductores` no responde (al asignar) |

## Ejecutar

1. Iniciar MySQL (la base `db_vehiculos` se crea sola) y `ms-conductores` (8083).
2. En Windows, `.\mvnw.cmd spring-boot:run`. En Linux o Mac, `./mvnw spring-boot:run`.

El perfil `dev` carga 25 vehículos inventados si la tabla está vacía: 20 con conductor y 5 libres.

Variables opcionales: `DB_URL`, `DB_USER`, `DB_PASSWORD` y `MS_CONDUCTORES_URL`.

## Pruebas

`.\mvnw.cmd verify` corre 32 pruebas y no necesita MySQL ni `ms-conductores`: usa H2 en memoria con las mismas
migraciones de Flyway y un doble de `ms-conductores`. Cubren los permisos de cada rol, los QR falsificados, el conductor
desactivado, dos asignaciones a la vez y los errores de `ms-conductores`.
