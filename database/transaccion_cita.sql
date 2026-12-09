
USE psicocitas;

CREATE TABLE IF NOT EXISTS transaccion_cita (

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

    CONSTRAINT fk_transaccion_cita
        FOREIGN KEY (id_cita)
        REFERENCES cita(id_cita),

    CONSTRAINT fk_transaccion_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuario(id_usuario),

    INDEX idx_transaccion_cita (id_cita),

    INDEX idx_transaccion_usuario (id_usuario),

    INDEX idx_transaccion_fecha (fecha_operacion)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
