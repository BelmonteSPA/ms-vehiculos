-- El QR ahora termina en 16 caracteres al azar: BELMONTE:KDRT-42:9F3A61C2D07B4E58
-- NULL = el vehiculo no tiene un QR vigente
ALTER TABLE vehiculos MODIFY COLUMN codigo_qr VARCHAR(40) NULL;

-- Los QR antiguos se podian adivinar, asi que dejan de servir. El administrador genera el nuevo: PATCH /vehiculos/{id}/qr
UPDATE vehiculos SET codigo_qr = NULL;
