-- Seleccionar previamente la base de PsicoCitas.
SET @canal = IF(EXISTS(
  SELECT 1 FROM information_schema.columns WHERE table_schema = DATABASE()
    AND table_name = 'paciente' AND column_name = 'canal_recordatorio'),
  'SELECT 1', 'ALTER TABLE paciente ADD COLUMN canal_recordatorio VARCHAR(10) DEFAULT NULL');
PREPARE cambio FROM @canal;
EXECUTE cambio;
DEALLOCATE PREPARE cambio;

CREATE TABLE IF NOT EXISTS recordatorio (
  id_recordatorio INT NOT NULL AUTO_INCREMENT,
  id_cita INT NOT NULL,
  fecha_cita DATETIME NOT NULL,
  canal VARCHAR(10) NOT NULL,
  estado VARCHAR(12) NOT NULL,
  intentos INT NOT NULL DEFAULT 0,
  ultimo_intento DATETIME DEFAULT NULL,
  mensaje VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (id_recordatorio),
  UNIQUE KEY uk_aviso_cita (id_cita, fecha_cita, canal),
  CONSTRAINT fk_recordatorio_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
