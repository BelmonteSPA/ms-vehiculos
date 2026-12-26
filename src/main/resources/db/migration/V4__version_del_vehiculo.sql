-- Dos cambios a la vez sobre el mismo vehiculo: Hibernate compara este numero antes de guardar (@Version)
ALTER TABLE vehiculos ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
