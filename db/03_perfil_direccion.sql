-- EFT: el perfil guarda la dirección habitual del usuario.
-- Ejecutar UNA vez en gotita_db antes de desplegar la nueva versión de la API
-- (la API arranca con ddl-auto=validate y no inicia si falta la columna).
ALTER TABLE usuario ADD COLUMN IF NOT EXISTS direccion VARCHAR(200) NULL;
