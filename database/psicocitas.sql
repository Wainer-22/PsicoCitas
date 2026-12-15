-- PsicoCitas: instalacion local de demostracion.
-- Ejecutar SOLO si la base psicocitas no existe. No elimina datos.
-- Si ya existe, usar database/transaccion_cita.sql para actualizar.
-- Cuentas ficticias; no utilizar en produccion.
SET NAMES utf8mb4;
CREATE DATABASE `psicocitas` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `psicocitas`;

CREATE TABLE `usuario` (
  `id_usuario` int NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `apellidos` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `contrasena` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `correo` varchar(120) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `rol` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_usuario`),
  UNIQUE KEY `UK2mlfr087gb1ce55f2j87o74t` (`correo`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `especialidad` (
  `id_especialidad` int NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `descripcion` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nombre` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_especialidad`),
  UNIQUE KEY `UKt1d8l1jfavmv5l7rf1ub9pt20` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `estado_cita` (
  `id_estado` int NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nombre` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_estado`),
  UNIQUE KEY `UKv8b7m32o56eknpuvctud7a1b` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `paciente` (
  `id_paciente` int NOT NULL AUTO_INCREMENT,
  `canal_recordatorio` varchar(10) DEFAULT NULL,
  `activo` bit(1) NOT NULL,
  `apellidos` varchar(80) COLLATE utf8mb4_unicode_ci NOT NULL,
  `correo` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `telefono` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_usuario` int DEFAULT NULL,
  PRIMARY KEY (`id_paciente`),
  UNIQUE KEY `UKfkia3okytet08hwlgoj025ocp` (`correo`),
  UNIQUE KEY `UKceavpmeu1xfxnbtdhbxpwfyvo` (`id_usuario`),
  CONSTRAINT `FK1vx4fcl7eb0wbyvff1184dr0m` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `psicologo` (
  `id_psicologo` int NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `descripcion` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `numero_colegiado` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `telefono` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id_especialidad` int NOT NULL,
  `id_usuario` int NOT NULL,
  PRIMARY KEY (`id_psicologo`),
  UNIQUE KEY `UKcmmbwb7uwx1rfcycnwxyagmyi` (`id_usuario`),
  UNIQUE KEY `UK19ibbi2xhd1heaj4it7xb9otr` (`numero_colegiado`),
  KEY `FK8x7plsu8yrgoblreqh1ggwkwg` (`id_especialidad`),
  CONSTRAINT `FK8x7plsu8yrgoblreqh1ggwkwg` FOREIGN KEY (`id_especialidad`) REFERENCES `especialidad` (`id_especialidad`),
  CONSTRAINT `FKibpq21wav989l9o392ju4k2jo` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS psicologo_especialidad (
  id_psicologo INT NOT NULL,
  id_especialidad INT NOT NULL,
  PRIMARY KEY (id_psicologo, id_especialidad),
  CONSTRAINT fk_adicional_psicologo FOREIGN KEY (id_psicologo) REFERENCES psicologo (id_psicologo),
  CONSTRAINT fk_adicional_especialidad FOREIGN KEY (id_especialidad) REFERENCES especialidad (id_especialidad)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `horario` (
  `id_horario` int NOT NULL AUTO_INCREMENT,
  `activo` bit(1) NOT NULL,
  `dia_semana` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `duracion_sesion` int NOT NULL,
  `hora_fin` time DEFAULT NULL,
  `hora_inicio` time DEFAULT NULL,
  `id_psicologo` int NOT NULL,
  PRIMARY KEY (`id_horario`),
  KEY `FK3rwknx4gfnqwij6nh55r978jy` (`id_psicologo`),
  CONSTRAINT `FK3rwknx4gfnqwij6nh55r978jy` FOREIGN KEY (`id_psicologo`) REFERENCES `psicologo` (`id_psicologo`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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
    CONSTRAINT fk_bloqueo_psicologo FOREIGN KEY (id_psicologo) REFERENCES psicologo (id_psicologo),
    CONSTRAINT chk_bloqueo_periodo CHECK (fecha_inicio <= fecha_fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `cita` (
  `id_cita` int NOT NULL AUTO_INCREMENT,
  `duracion_sesion` int DEFAULT NULL,
  `motivo_cancelacion` varchar(50) DEFAULT NULL,
  `comentario_cancelacion` varchar(300) DEFAULT NULL,
  `enlace_sesion` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `estado` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha` date NOT NULL,
  `hora` time NOT NULL,
  `id_paciente` int NOT NULL,
  `id_psicologo` int NOT NULL,
  `modalidad` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id_cita`),
  KEY `FKkco5pahr6ck6x7njrnoxv67g1` (`estado`),
  KEY `FK7fljkhue1c7r80b4li70f6fh3` (`id_paciente`),
  KEY `FKdabo2f2md0epcragtcaeqhtt3` (`id_psicologo`),
  CONSTRAINT `FK7fljkhue1c7r80b4li70f6fh3` FOREIGN KEY (`id_paciente`) REFERENCES `paciente` (`id_paciente`),
  CONSTRAINT `FKdabo2f2md0epcragtcaeqhtt3` FOREIGN KEY (`id_psicologo`) REFERENCES `psicologo` (`id_psicologo`),
  CONSTRAINT `FKkco5pahr6ck6x7njrnoxv67g1` FOREIGN KEY (`estado`) REFERENCES `estado_cita` (`nombre`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS nota_clinica (
    id_nota INT NOT NULL AUTO_INCREMENT,
    id_cita INT NOT NULL,
    contenido TEXT NOT NULL,
    fecha_creacion DATETIME(6) NOT NULL,
    fecha_actualizacion DATETIME(6) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id_nota),
    UNIQUE KEY uk_nota_cita (id_cita),
    CONSTRAINT fk_nota_cita FOREIGN KEY (id_cita) REFERENCES cita (id_cita)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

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

CREATE TABLE `notificacion` (
  `id_notificacion` int NOT NULL AUTO_INCREMENT,
  `fecha_creacion` datetime(6) NOT NULL,
  `leida` bit(1) NOT NULL,
  `mensaje` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `titulo` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id_usuario` int NOT NULL,
  PRIMARY KEY (`id_notificacion`),
  KEY `FKcl7wnfwly3cree0u7ghsy10tu` (`id_usuario`),
  CONSTRAINT `FKcl7wnfwly3cree0u7ghsy10tu` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `valoracion` (
  `id_valoracion` int NOT NULL AUTO_INCREMENT,
  `comentario` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fecha_creacion` datetime(6) NOT NULL,
  `puntuacion` int NOT NULL,
  `id_cita` int NOT NULL,
  PRIMARY KEY (`id_valoracion`),
  UNIQUE KEY `UK8xediymovsrrsu1sajiw57y4o` (`id_cita`),
  CONSTRAINT `FKmn6xp3vxa5ei2ukbcofnaic3e` FOREIGN KEY (`id_cita`) REFERENCES `cita` (`id_cita`),
  CONSTRAINT `valoracion_chk_1` CHECK (((`puntuacion` <= 5) and (`puntuacion` >= 1)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `transaccion_cita` (
  `id_transaccion` int NOT NULL AUTO_INCREMENT,
  `id_cita` int NOT NULL,
  `id_usuario` int NOT NULL,
  `tipo_operacion` varchar(30) NOT NULL,
  `fecha_operacion` datetime NOT NULL,
  `fecha_anterior` date DEFAULT NULL,
  `hora_anterior` time DEFAULT NULL,
  `fecha_nueva` date DEFAULT NULL,
  `hora_nueva` time DEFAULT NULL,
  `estado_anterior` varchar(30) DEFAULT NULL,
  `estado_nuevo` varchar(30) NOT NULL,
  PRIMARY KEY (`id_transaccion`),
  KEY `idx_transaccion_cita` (`id_cita`),
  KEY `idx_transaccion_usuario` (`id_usuario`),
  KEY `idx_transaccion_fecha` (`fecha_operacion`),
  CONSTRAINT `fk_transaccion_cita` FOREIGN KEY (`id_cita`) REFERENCES `cita` (`id_cita`),
  CONSTRAINT `fk_transaccion_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id_usuario`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Datos iniciales de demostracion.
START TRANSACTION;
INSERT INTO `usuario` VALUES (1,b'1','Ruiz','pbkdf2$210000$XU1jFLfHmqMd7B6IKKtwpg==$Rg7l50awQGLPGWaI4rDRyHlP+n2TPf2vZN7UOBc+f3A=','valentina@example.com','Valentina','PSICOLOGO'),(2,b'1','Castillo','pbkdf2$210000$gn1LJkqkr6rdlFpNrm8e/w==$n/W2i2gBiR2iGcrSORbo+HlYpCM7+d4dhoMWvhtG4Qs=','mateo@example.com','Mateo','PSICOLOGO'),(3,b'1','Herrera','pbkdf2$210000$mRVaSc26AyXIm+04mxe1YA==$qKN07KXyato15jeTscghfSa/aqh+bcLBSeNqutrdTSA=','lucia@example.com','Lucia','PSICOLOGO');
INSERT INTO `especialidad` VALUES (1,b'1',NULL,'Psicologia clinica'),(2,b'1',NULL,'Ansiedad y gestion emocional'),(3,b'1',NULL,'Terapia cognitivo-conductual'),(4,b'1',NULL,'Autoestima y relaciones');
INSERT INTO `estado_cita` VALUES (1,NULL,'PROGRAMADA'),(2,NULL,'CONFIRMADA'),(3,NULL,'COMPLETADA'),(4,NULL,'CANCELADA'),(5,NULL,'REPROGRAMADA'),(6,NULL,'INASISTENCIA');
INSERT INTO `psicologo` VALUES (1,b'1',NULL,NULL,NULL,2,1),(2,b'1',NULL,NULL,NULL,3,2),(3,b'1',NULL,NULL,NULL,4,3);
INSERT INTO `horario` VALUES (1,b'1','Lunes',50,'18:00:00','09:00:00',1),(2,b'1','Martes',50,'18:00:00','09:00:00',1),(3,b'1','Miércoles',50,'18:00:00','09:00:00',1),(4,b'1','Jueves',50,'18:00:00','09:00:00',1),(5,b'1','Viernes',50,'14:00:00','09:00:00',1),(6,b'0','Sábado',50,'18:00:00','09:00:00',1),(7,b'0','Domingo',50,'18:00:00','09:00:00',1),(8,b'1','Lunes',50,'18:00:00','09:00:00',2),(9,b'1','Martes',50,'18:00:00','09:00:00',2),(10,b'1','Miércoles',50,'18:00:00','09:00:00',2),(11,b'1','Jueves',50,'18:00:00','09:00:00',2),(12,b'1','Viernes',50,'14:00:00','09:00:00',2),(13,b'0','Sábado',50,'18:00:00','09:00:00',2),(14,b'0','Domingo',50,'18:00:00','09:00:00',2),(15,b'1','Lunes',50,'18:00:00','09:00:00',3),(16,b'1','Martes',50,'18:00:00','09:00:00',3),(17,b'1','Miércoles',50,'18:00:00','09:00:00',3),(18,b'1','Jueves',50,'18:00:00','09:00:00',3),(19,b'1','Viernes',50,'14:00:00','09:00:00',3),(20,b'0','Sábado',50,'18:00:00','09:00:00',3),(21,b'0','Domingo',50,'18:00:00','09:00:00',3);
COMMIT;
