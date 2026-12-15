-- Seleccionar previamente la base de PsicoCitas. Compatible con ddl-auto=update.
SET @agregar_motivo = IF(EXISTS(
    SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
        AND table_name = 'cita' AND column_name = 'motivo_cancelacion'),
    'SELECT 1', 'ALTER TABLE cita ADD COLUMN motivo_cancelacion VARCHAR(50) NULL');
PREPARE cambio FROM @agregar_motivo;
EXECUTE cambio;
DEALLOCATE PREPARE cambio;

SET @agregar_comentario = IF(EXISTS(
    SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
        AND table_name = 'cita' AND column_name = 'comentario_cancelacion'),
    'SELECT 1', 'ALTER TABLE cita ADD COLUMN comentario_cancelacion VARCHAR(300) NULL');
PREPARE cambio FROM @agregar_comentario;
EXECUTE cambio;
DEALLOCATE PREPARE cambio;
