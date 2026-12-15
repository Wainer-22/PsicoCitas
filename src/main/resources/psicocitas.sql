/*
  Script de creación de la base de datos de PsicoCitas.
  Crea las tablas y carga datos ficticios para una demostración local.
  Ejecutar solo si la base psicocitas todavía no existe.
*/

-- Creación del esquema
SET NAMES utf8mb4;
CREATE DATABASE psicocitas
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE psicocitas;

-- --- Sección de creación de tablas ---

-- Tabla de usuarios
CREATE TABLE usuario (
  id_usuario INT NOT NULL AUTO_INCREMENT,
  activo BIT(1) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  contrasena VARCHAR(255) NOT NULL,
  correo VARCHAR(120) NOT NULL,
  nombre VARCHAR(50) NOT NULL,
  rol VARCHAR(20) NOT NULL,
  PRIMARY KEY (id_usuario),
  UNIQUE KEY uk_usuario_correo (correo)
) ENGINE = InnoDB;

-- Tabla de especialidades
CREATE TABLE especialidad (
  id_especialidad INT NOT NULL AUTO_INCREMENT,
  activo BIT(1) NOT NULL,
  descripcion VARCHAR(500) NULL,
  nombre VARCHAR(100) NOT NULL,
  PRIMARY KEY (id_especialidad),
  UNIQUE KEY uk_especialidad_nombre (nombre)
) ENGINE = InnoDB;

-- Tabla de estados de cita
CREATE TABLE estado_cita (
  id_estado INT NOT NULL AUTO_INCREMENT,
  descripcion VARCHAR(200) NULL,
  nombre VARCHAR(30) NOT NULL,
  PRIMARY KEY (id_estado),
  UNIQUE KEY uk_estado_cita_nombre (nombre)
) ENGINE = InnoDB;

-- Tabla de pacientes
CREATE TABLE paciente (
  id_paciente INT NOT NULL AUTO_INCREMENT,
  canal_recordatorio VARCHAR(10) NULL,
  activo BIT(1) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  correo VARCHAR(255) NOT NULL,
  nombre VARCHAR(50) NOT NULL,
  telefono VARCHAR(20) NOT NULL,
  id_usuario INT NULL,
  PRIMARY KEY (id_paciente),
  UNIQUE KEY uk_paciente_correo (correo),
  UNIQUE KEY uk_paciente_usuario (id_usuario),
  CONSTRAINT fk_paciente_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE = InnoDB;

-- Tabla de psicólogos
CREATE TABLE psicologo (
  id_psicologo INT NOT NULL AUTO_INCREMENT,
  activo BIT(1) NOT NULL,
  descripcion VARCHAR(500) NULL,
  numero_colegiado VARCHAR(30) NULL,
  telefono VARCHAR(20) NULL,
  id_especialidad INT NOT NULL,
  id_usuario INT NOT NULL,
  PRIMARY KEY (id_psicologo),
  UNIQUE KEY uk_psicologo_usuario (id_usuario),
  UNIQUE KEY uk_psicologo_numero_colegiado (numero_colegiado),
  INDEX fk_psicologo_especialidad (id_especialidad),
  CONSTRAINT fk_psicologo_especialidad FOREIGN KEY (id_especialidad) REFERENCES especialidad(id_especialidad),
  CONSTRAINT fk_psicologo_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE = InnoDB;

-- Tabla de especialidades adicionales de cada psicólogo
CREATE TABLE IF NOT EXISTS psicologo_especialidad (
  id_psicologo INT NOT NULL,
  id_especialidad INT NOT NULL,
  PRIMARY KEY (id_psicologo, id_especialidad),
  CONSTRAINT fk_adicional_psicologo FOREIGN KEY (id_psicologo) REFERENCES psicologo(id_psicologo),
  CONSTRAINT fk_adicional_especialidad FOREIGN KEY (id_especialidad) REFERENCES especialidad(id_especialidad)
) ENGINE = InnoDB;

-- Tabla de horarios semanales
CREATE TABLE horario (
  id_horario INT NOT NULL AUTO_INCREMENT,
  activo BIT(1) NOT NULL,
  dia_semana VARCHAR(255) NOT NULL,
  duracion_sesion INT NOT NULL,
  hora_fin TIME NULL,
  hora_inicio TIME NULL,
  id_psicologo INT NOT NULL,
  PRIMARY KEY (id_horario),
  INDEX fk_horario_psicologo (id_psicologo),
  CONSTRAINT fk_horario_psicologo FOREIGN KEY (id_psicologo) REFERENCES psicologo(id_psicologo)
) ENGINE = InnoDB;

-- Tabla de bloqueos de fechas
CREATE TABLE IF NOT EXISTS bloqueo_fecha (
  id_bloqueo INT NOT NULL AUTO_INCREMENT,
  id_psicologo INT NOT NULL,
  fecha_inicio DATE NOT NULL,
  fecha_fin DATE NOT NULL,
  motivo VARCHAR(30) NOT NULL,
  detalle VARCHAR(300),
  fecha_creacion DATETIME(6) NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id_bloqueo),
  INDEX idx_bloqueo_periodo (id_psicologo, fecha_inicio, fecha_fin),
  CONSTRAINT fk_bloqueo_psicologo FOREIGN KEY (id_psicologo) REFERENCES psicologo(id_psicologo),
  CONSTRAINT chk_bloqueo_periodo CHECK (fecha_inicio <= fecha_fin)
) ENGINE = InnoDB;

-- Tabla de citas
CREATE TABLE cita (
  id_cita INT NOT NULL AUTO_INCREMENT,
  duracion_sesion INT NULL,
  motivo_cancelacion VARCHAR(50) NULL,
  comentario_cancelacion VARCHAR(300) NULL,
  enlace_sesion VARCHAR(500) NULL,
  estado VARCHAR(255) NOT NULL,
  fecha DATE NOT NULL,
  hora TIME NOT NULL,
  id_paciente INT NOT NULL,
  id_psicologo INT NOT NULL,
  modalidad VARCHAR(255) NOT NULL,
  PRIMARY KEY (id_cita),
  INDEX fk_cita_estado (estado),
  INDEX fk_cita_paciente (id_paciente),
  INDEX fk_cita_psicologo (id_psicologo),
  CONSTRAINT fk_cita_paciente FOREIGN KEY (id_paciente) REFERENCES paciente(id_paciente),
  CONSTRAINT fk_cita_psicologo FOREIGN KEY (id_psicologo) REFERENCES psicologo(id_psicologo),
  CONSTRAINT fk_cita_estado FOREIGN KEY (estado) REFERENCES estado_cita(nombre)
) ENGINE = InnoDB;

-- Tabla de notas clínicas
CREATE TABLE IF NOT EXISTS nota_clinica (
  id_nota INT NOT NULL AUTO_INCREMENT,
  id_cita INT NOT NULL,
  contenido TEXT NOT NULL,
  fecha_creacion DATETIME(6) NOT NULL,
  fecha_actualizacion DATETIME(6) NOT NULL,
  version BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id_nota),
  UNIQUE KEY uk_nota_cita (id_cita),
  CONSTRAINT fk_nota_cita FOREIGN KEY (id_cita) REFERENCES cita(id_cita)
) ENGINE = InnoDB;

-- Tabla de recordatorios
CREATE TABLE IF NOT EXISTS recordatorio (
  id_recordatorio INT NOT NULL AUTO_INCREMENT,
  id_cita INT NOT NULL,
  fecha_cita DATETIME NOT NULL,
  canal VARCHAR(10) NOT NULL,
  estado VARCHAR(12) NOT NULL,
  intentos INT NOT NULL DEFAULT 0,
  ultimo_intento DATETIME NULL,
  mensaje VARCHAR(255) NULL,
  PRIMARY KEY (id_recordatorio),
  UNIQUE KEY uk_aviso_cita (id_cita, fecha_cita, canal),
  CONSTRAINT fk_recordatorio_cita FOREIGN KEY (id_cita) REFERENCES cita(id_cita)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- Tabla de notificaciones
CREATE TABLE notificacion (
  id_notificacion INT NOT NULL AUTO_INCREMENT,
  fecha_creacion DATETIME(6) NOT NULL,
  leida BIT(1) NOT NULL,
  mensaje VARCHAR(500) NOT NULL,
  titulo VARCHAR(100) NOT NULL,
  id_usuario INT NOT NULL,
  PRIMARY KEY (id_notificacion),
  INDEX fk_notificacion_usuario (id_usuario),
  CONSTRAINT fk_notificacion_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE = InnoDB;

-- Tabla de valoraciones
CREATE TABLE valoracion (
  id_valoracion INT NOT NULL AUTO_INCREMENT,
  comentario VARCHAR(500) NULL,
  fecha_creacion DATETIME(6) NOT NULL,
  puntuacion INT NOT NULL,
  id_cita INT NOT NULL,
  PRIMARY KEY (id_valoracion),
  UNIQUE KEY uk_valoracion_cita (id_cita),
  CONSTRAINT fk_valoracion_cita FOREIGN KEY (id_cita) REFERENCES cita(id_cita),
  CONSTRAINT valoracion_chk_1 CHECK (puntuacion <= 5 AND puntuacion >= 1)
) ENGINE = InnoDB;

-- Tabla de transacciones de citas
CREATE TABLE transaccion_cita (
  id_transaccion INT NOT NULL AUTO_INCREMENT,
  id_cita INT NOT NULL,
  id_usuario INT NOT NULL,
  tipo_operacion VARCHAR(30) NOT NULL,
  fecha_operacion DATETIME NOT NULL,
  fecha_anterior DATE NULL,
  hora_anterior TIME NULL,
  fecha_nueva DATE NULL,
  hora_nueva TIME NULL,
  estado_anterior VARCHAR(30) NULL,
  estado_nuevo VARCHAR(30) NOT NULL,
  PRIMARY KEY (id_transaccion),
  INDEX idx_transaccion_cita (id_cita),
  INDEX idx_transaccion_usuario (id_usuario),
  INDEX idx_transaccion_fecha (fecha_operacion),
  CONSTRAINT fk_transaccion_cita FOREIGN KEY (id_cita) REFERENCES cita(id_cita),
  CONSTRAINT fk_transaccion_usuario FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- --- Sección de inserción de datos de demostración ---

START TRANSACTION;

-- Inserción de usuarios de los psicólogos
INSERT INTO usuario (id_usuario, activo, apellidos, contrasena, correo, nombre, rol) VALUES
  (1, TRUE, 'Ruiz', 'pbkdf2$210000$XU1jFLfHmqMd7B6IKKtwpg==$Rg7l50awQGLPGWaI4rDRyHlP+n2TPf2vZN7UOBc+f3A=', 'valentina@example.com', 'Valentina', 'PSICOLOGO'),
  (2, TRUE, 'Castillo', 'pbkdf2$210000$gn1LJkqkr6rdlFpNrm8e/w==$n/W2i2gBiR2iGcrSORbo+HlYpCM7+d4dhoMWvhtG4Qs=', 'mateo@example.com', 'Mateo', 'PSICOLOGO'),
  (3, TRUE, 'Herrera', 'pbkdf2$210000$mRVaSc26AyXIm+04mxe1YA==$qKN07KXyato15jeTscghfSa/aqh+bcLBSeNqutrdTSA=', 'lucia@example.com', 'Lucia', 'PSICOLOGO');

-- Administrador de demostracion para uso local. No usar en produccion.
-- En una base existente, ejecutar solo este INSERT. Conserva cualquier cuenta con el mismo correo.
INSERT INTO usuario (activo, apellidos, contrasena, correo, nombre, rol)
SELECT TRUE, 'Local', 'pbkdf2$210000$qWPHNQ/aDCUipBo+WVNkkA==$xvBxcDiN7V55Zz/FGNuXnTPIJ0i4FYDo0cWDyN1UiSY=',
       'admin.local@example.org', 'Administrador', 'ADMINISTRADOR'
WHERE NOT EXISTS (SELECT 1 FROM usuario WHERE correo = 'admin.local@example.org');

-- Inserción de especialidades
INSERT INTO especialidad (id_especialidad, activo, descripcion, nombre) VALUES
  (1, TRUE, NULL, 'Psicologia clinica'),
  (2, TRUE, NULL, 'Ansiedad y gestion emocional'),
  (3, TRUE, NULL, 'Terapia cognitivo-conductual'),
  (4, TRUE, NULL, 'Autoestima y relaciones');

-- Inserción de estados de cita
INSERT INTO estado_cita (id_estado, descripcion, nombre) VALUES
  (1, NULL, 'PROGRAMADA'),
  (2, NULL, 'CONFIRMADA'),
  (3, NULL, 'COMPLETADA'),
  (4, NULL, 'CANCELADA'),
  (5, NULL, 'REPROGRAMADA'),
  (6, NULL, 'INASISTENCIA');

-- Inserción de psicólogos
INSERT INTO psicologo (id_psicologo, activo, descripcion, numero_colegiado, telefono, id_especialidad, id_usuario) VALUES
  (1, TRUE, NULL, NULL, NULL, 2, 1),
  (2, TRUE, NULL, NULL, NULL, 3, 2),
  (3, TRUE, NULL, NULL, NULL, 4, 3);

-- Inserción de horarios semanales
INSERT INTO horario (id_horario, activo, dia_semana, duracion_sesion, hora_fin, hora_inicio, id_psicologo) VALUES
  (1, TRUE, 'Lunes', 50, '18:00:00', '09:00:00', 1),
  (2, TRUE, 'Martes', 50, '18:00:00', '09:00:00', 1),
  (3, TRUE, 'Miércoles', 50, '18:00:00', '09:00:00', 1),
  (4, TRUE, 'Jueves', 50, '18:00:00', '09:00:00', 1),
  (5, TRUE, 'Viernes', 50, '14:00:00', '09:00:00', 1),
  (6, FALSE, 'Sábado', 50, '18:00:00', '09:00:00', 1),
  (7, FALSE, 'Domingo', 50, '18:00:00', '09:00:00', 1),
  (8, TRUE, 'Lunes', 50, '18:00:00', '09:00:00', 2),
  (9, TRUE, 'Martes', 50, '18:00:00', '09:00:00', 2),
  (10, TRUE, 'Miércoles', 50, '18:00:00', '09:00:00', 2),
  (11, TRUE, 'Jueves', 50, '18:00:00', '09:00:00', 2),
  (12, TRUE, 'Viernes', 50, '14:00:00', '09:00:00', 2),
  (13, FALSE, 'Sábado', 50, '18:00:00', '09:00:00', 2),
  (14, FALSE, 'Domingo', 50, '18:00:00', '09:00:00', 2),
  (15, TRUE, 'Lunes', 50, '18:00:00', '09:00:00', 3),
  (16, TRUE, 'Martes', 50, '18:00:00', '09:00:00', 3),
  (17, TRUE, 'Miércoles', 50, '18:00:00', '09:00:00', 3),
  (18, TRUE, 'Jueves', 50, '18:00:00', '09:00:00', 3),
  (19, TRUE, 'Viernes', 50, '14:00:00', '09:00:00', 3),
  (20, FALSE, 'Sábado', 50, '18:00:00', '09:00:00', 3),
  (21, FALSE, 'Domingo', 50, '18:00:00', '09:00:00', 3);

COMMIT;
