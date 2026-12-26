-- Un conductor maneja un solo vehiculo. Lo garantiza la base de datos aunque lleguen dos asignaciones a la vez.
-- UNIQUE permite varios NULL, asi que puede haber muchos vehiculos sin conductor
ALTER TABLE vehiculos ADD CONSTRAINT uk_vehiculos_conductor UNIQUE (id_conductor);
ALTER TABLE vehiculos DROP INDEX idx_vehiculos_conductor;
