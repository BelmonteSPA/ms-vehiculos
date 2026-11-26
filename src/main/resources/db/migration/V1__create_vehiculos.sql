CREATE TABLE vehiculos (
    id_vehiculo          BIGINT AUTO_INCREMENT PRIMARY KEY,
    patente              VARCHAR(10)  NOT NULL,
    marca                VARCHAR(50)  NOT NULL,
    modelo               VARCHAR(50)  NOT NULL,
    anio                 INT          NOT NULL,
    color                VARCHAR(30)  NOT NULL,
    capacidad_pasajeros  INT          NOT NULL,
    codigo_qr            VARCHAR(30)  NOT NULL,
    id_conductor         BIGINT       NULL,
    activo               BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_vehiculos_patente UNIQUE (patente),
    CONSTRAINT uk_vehiculos_codigo_qr UNIQUE (codigo_qr),
    INDEX idx_vehiculos_conductor (id_conductor)
);
