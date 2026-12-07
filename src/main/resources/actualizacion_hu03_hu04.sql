USE pejibayera_del_este;

-- HU-03: preferencias independientes de correo y bandeja interna.
SET @col_plataforma = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'usuario'
      AND column_name = 'recibir_notificaciones_plataforma'
);
SET @sql_plataforma = IF(@col_plataforma = 0,
    'ALTER TABLE usuario ADD COLUMN recibir_notificaciones_plataforma TINYINT(1) NOT NULL DEFAULT 1',
    'SELECT 1');
PREPARE stmt_plataforma FROM @sql_plataforma;
EXECUTE stmt_plataforma;
DEALLOCATE PREPARE stmt_plataforma;

SET @col_correo = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'usuario'
      AND column_name = 'recibir_notificaciones_correo'
);
SET @sql_correo = IF(@col_correo = 0,
    'ALTER TABLE usuario ADD COLUMN recibir_notificaciones_correo TINYINT(1) NOT NULL DEFAULT 1',
    'SELECT 1');
PREPARE stmt_correo FROM @sql_correo;
EXECUTE stmt_correo;
DEALLOCATE PREPARE stmt_correo;

CREATE TABLE IF NOT EXISTS notificacion (
    id_notificacion INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_pedido INT NULL,
    tipo VARCHAR(40) NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    mensaje VARCHAR(1000) NOT NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    leida TINYINT(1) NOT NULL DEFAULT 0,
    INDEX idx_notificacion_usuario_fecha (id_usuario, fecha_creacion),
    INDEX idx_notificacion_pedido (id_pedido),
    CONSTRAINT fk_notificacion_usuario FOREIGN KEY (id_usuario)
        REFERENCES usuario(id_usuario),
    CONSTRAINT fk_notificacion_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido(id_pedido)
);

-- HU-04: línea de tiempo de estados y motivo de cancelación.
CREATE TABLE IF NOT EXISTS historial_estado_pedido (
    id_historial INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    estado_anterior VARCHAR(30) NULL,
    estado_nuevo VARCHAR(30) NOT NULL,
    motivo VARCHAR(500) NULL,
    usuario_responsable VARCHAR(150) NULL,
    fecha_cambio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_historial_pedido_fecha (id_pedido, fecha_cambio),
    CONSTRAINT fk_historial_pedido FOREIGN KEY (id_pedido)
        REFERENCES pedido(id_pedido)
);

-- Registra el estado actual como punto inicial para los pedidos que ya existían.
INSERT INTO historial_estado_pedido
    (id_pedido, estado_anterior, estado_nuevo, motivo, usuario_responsable, fecha_cambio)
SELECT p.id_pedido, NULL, p.estado,
       'Estado inicial registrado al habilitar el seguimiento.',
       'Sistema', p.fecha
FROM pedido p
WHERE NOT EXISTS (
    SELECT 1 FROM historial_estado_pedido h WHERE h.id_pedido = p.id_pedido
);
