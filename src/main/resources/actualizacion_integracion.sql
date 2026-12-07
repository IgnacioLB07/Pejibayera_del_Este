USE pejibayera_del_este;

-- Crear las tablas nuevas si todavía no existen.
CREATE TABLE IF NOT EXISTS pago (
    id_pago INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    metodo_pago VARCHAR(50) NOT NULL,
    monto DECIMAL(10,2) NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    referencia_transaccion VARCHAR(255),
    fecha_pago DATETIME NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    comprobante_enviado TINYINT(1) NOT NULL DEFAULT 0,
    UNIQUE (id_pedido),
    FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido),
    CHECK (monto >= 0)
);

CREATE TABLE IF NOT EXISTS factura (
    id_factura INT AUTO_INCREMENT PRIMARY KEY,
    numero_factura VARCHAR(50) NOT NULL,
    id_pedido INT NOT NULL,
    total DECIMAL(12,2) NOT NULL,
    fecha_emision DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(30) NOT NULL DEFAULT 'Emitida',
    UNIQUE (numero_factura),
    UNIQUE (id_pedido),
    FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido),
    CHECK (total >= 0)
);

CREATE TABLE IF NOT EXISTS auditoria (
    id_auditoria INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NULL,
    usuario VARCHAR(150),
    accion VARCHAR(250) NOT NULL,
    detalle VARCHAR(500),
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ip VARCHAR(50)
);

-- Agregar comprobante_enviado a una tabla pago previa, si todavía no existe.
SET @col_pago = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'pago'
      AND column_name = 'comprobante_enviado'
);
SET @sql_pago = IF(@col_pago = 0,
    'ALTER TABLE pago ADD COLUMN comprobante_enviado TINYINT(1) NOT NULL DEFAULT 0',
    'SELECT 1');
PREPARE stmt_pago FROM @sql_pago;
EXECUTE stmt_pago;
DEALLOCATE PREPARE stmt_pago;

-- Agregar id_empresa a una tabla auditoria previa, si todavía no existe.
SET @col_auditoria = (
    SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'auditoria'
      AND column_name = 'id_empresa'
);
SET @sql_auditoria = IF(@col_auditoria = 0,
    'ALTER TABLE auditoria ADD COLUMN id_empresa INT NULL',
    'SELECT 1');
PREPARE stmt_auditoria FROM @sql_auditoria;
EXECUTE stmt_auditoria;
DEALLOCATE PREPARE stmt_auditoria;
