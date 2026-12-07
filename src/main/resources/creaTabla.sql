CREATE DATABASE IF NOT EXISTS pejibayera_del_este
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE pejibayera_del_este;

-- ===================== TABLAS PRINCIPALES =====================

CREATE TABLE IF NOT EXISTS empresa (
    id_empresa INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500),
    correo VARCHAR(100) NOT NULL,
    telefono VARCHAR(20),
    direccion VARCHAR(250),
    estado TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE (correo)
);

CREATE TABLE IF NOT EXISTS rol (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL,
    descripcion VARCHAR(250),
    UNIQUE (nombre)
);

CREATE TABLE IF NOT EXISTS permiso (
    id_permiso INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(250),
    UNIQUE (nombre)
);

CREATE TABLE IF NOT EXISTS rol_permiso (
    id_rol INT NOT NULL,
    id_permiso INT NOT NULL,
    PRIMARY KEY (id_rol, id_permiso),
    FOREIGN KEY (id_rol) REFERENCES rol(id_rol),
    FOREIGN KEY (id_permiso) REFERENCES permiso(id_permiso)
);

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NULL,
    id_rol INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    apellido VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL,
    password VARCHAR(255) NOT NULL,
    telefono VARCHAR(20),
    estado TINYINT(1) NOT NULL DEFAULT 1,
    fecha_registro DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    recibir_notificaciones_plataforma TINYINT(1) NOT NULL DEFAULT 1,
    recibir_notificaciones_correo TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE (correo),
    FOREIGN KEY (id_empresa) REFERENCES empresa(id_empresa),
    FOREIGN KEY (id_rol) REFERENCES rol(id_rol)
);

CREATE TABLE IF NOT EXISTS categoria (
    id_categoria INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(250),
    FOREIGN KEY (id_empresa) REFERENCES empresa(id_empresa)
);

CREATE TABLE IF NOT EXISTS producto (
    id_producto INT AUTO_INCREMENT PRIMARY KEY,
    id_empresa INT NOT NULL,
    id_categoria INT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(500),
    precio DECIMAL(10,2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    imagen VARCHAR(1024),
    estado TINYINT(1) NOT NULL DEFAULT 1,
    FOREIGN KEY (id_empresa) REFERENCES empresa(id_empresa),
    FOREIGN KEY (id_categoria) REFERENCES categoria(id_categoria),
    CHECK (precio >= 0),
    CHECK (stock >= 0)
);

CREATE TABLE IF NOT EXISTS carrito (
    id_carrito INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado VARCHAR(30) NOT NULL DEFAULT 'Activo',
    UNIQUE (id_usuario),
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario)
);

CREATE TABLE IF NOT EXISTS detalle_carrito (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_carrito INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL,
    precio DECIMAL(10,2) NOT NULL,
    UNIQUE (id_carrito, id_producto),
    FOREIGN KEY (id_carrito) REFERENCES carrito(id_carrito),
    FOREIGN KEY (id_producto) REFERENCES producto(id_producto),
    CHECK (cantidad > 0),
    CHECK (precio >= 0)
);

CREATE TABLE IF NOT EXISTS pedido (
    id_pedido INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_empresa INT NOT NULL,
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total DECIMAL(12,2) NOT NULL,
    estado VARCHAR(30) NOT NULL DEFAULT 'Pendiente',
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
    FOREIGN KEY (id_empresa) REFERENCES empresa(id_empresa),
    CHECK (total >= 0)
);

CREATE TABLE IF NOT EXISTS detalle_pedido (
    id_detalle INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL,
    precio_unitario DECIMAL(10,2) NOT NULL,
    subtotal DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido),
    FOREIGN KEY (id_producto) REFERENCES producto(id_producto),
    CHECK (cantidad > 0),
    CHECK (precio_unitario >= 0),
    CHECK (subtotal >= 0)
);

-- ===================== TABLAS DE INTEGRACIÓN =====================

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

-- ===================== HU-03 y HU-04 =====================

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
    FOREIGN KEY (id_usuario) REFERENCES usuario(id_usuario),
    FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido)
);

CREATE TABLE IF NOT EXISTS historial_estado_pedido (
    id_historial INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido INT NOT NULL,
    estado_anterior VARCHAR(30) NULL,
    estado_nuevo VARCHAR(30) NOT NULL,
    motivo VARCHAR(500) NULL,
    usuario_responsable VARCHAR(150) NULL,
    fecha_cambio DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_historial_pedido_fecha (id_pedido, fecha_cambio),
    FOREIGN KEY (id_pedido) REFERENCES pedido(id_pedido)
);

-- ===================== DATOS INICIALES =====================

INSERT IGNORE INTO rol (nombre, descripcion) VALUES
('Superadministrador', 'Administra toda la plataforma'),
('Administrador', 'Administra una empresa'),
('Cliente', 'Realiza compras y consulta pedidos');

INSERT IGNORE INTO permiso (nombre, descripcion) VALUES
('Administrar empresas', 'Registrar y gestionar empresas'),
('Administrar usuarios', 'Gestionar usuarios del sistema'),
('Administrar roles', 'Gestionar roles y permisos'),
('Administrar productos', 'Registrar y gestionar productos'),
('Administrar categorias', 'Gestionar categorias'),
('Administrar perfil', 'Consultar y actualizar perfil'),
('Consultar pedidos', 'Consultar pedidos'),
('Cambiar estado pedidos', 'Actualizar estado de pedidos'),
('Realizar compras', 'Crear pedidos y compras'),
('Consultar catalogo', 'Consultar productos disponibles');

-- Superadministrador: todos los permisos
INSERT IGNORE INTO rol_permiso (id_rol, id_permiso)
SELECT 1, id_permiso FROM permiso;

-- Administrador
INSERT IGNORE INTO rol_permiso (id_rol, id_permiso)
SELECT 2, id_permiso FROM permiso
WHERE nombre IN (
    'Administrar usuarios',
    'Administrar productos',
    'Administrar categorias',
    'Administrar perfil',
    'Consultar pedidos',
    'Cambiar estado pedidos',
    'Realizar compras',
    'Consultar catalogo'
);

-- Cliente
INSERT IGNORE INTO rol_permiso (id_rol, id_permiso)
SELECT 3, id_permiso FROM permiso
WHERE nombre IN (
    'Administrar perfil',
    'Consultar pedidos',
    'Realizar compras',
    'Consultar catalogo'
);

-- Empresa principal
INSERT IGNORE INTO empresa (nombre, descripcion, correo, telefono, direccion, estado)
VALUES (
    'Pejibayera del Este',
    'Empresa dedicada a la comercialización de pejibayes.',
    'pejibayeraEste@correo.com',
    '8888-4444',
    'Cartago, Costa Rica',
    1
);

SET @id_empresa = (SELECT id_empresa FROM empresa WHERE correo = 'pejibayeraEste@correo.com' LIMIT 1);

-- Categoría
INSERT IGNORE INTO categoria (id_empresa, nombre, descripcion)
VALUES (@id_empresa, 'Pejibayes', 'Productos frescos y preparados de pejibaye.');

-- Productos de ejemplo
INSERT IGNORE INTO producto (id_empresa, id_categoria, nombre, descripcion, precio, stock, imagen, estado)
VALUES
(@id_empresa, 1, 'Pejibaye fresco por kilo', 'Pejibayes frescos seleccionados.', 1500.00, 30, NULL, 1),
(@id_empresa, 1, 'Pejibaye cocinado por kilo', 'Pejibayes cocinados listos para consumir.', 2500.00, 20, NULL, 1),
(@id_empresa, 1, 'Combo familiar de pejibayes', 'Paquete familiar de pejibayes.', 4500.00, 15, NULL, 1),
(@id_empresa, 1, 'Harina de pejibaye', 'Harina elaborada a partir de pejibayes seleccionados.', 3000.00, 20, NULL, 1),
(@id_empresa, 1, 'Queque de pejibaye', 'Delicioso queque preparado con pejibaye.', 5000.00, 10, NULL, 1);

-- Registrar estado inicial de pedidos existentes (si los hay)
INSERT INTO historial_estado_pedido
    (id_pedido, estado_anterior, estado_nuevo, motivo, usuario_responsable, fecha_cambio)
SELECT p.id_pedido, NULL, p.estado,
       'Estado inicial registrado al habilitar el seguimiento.',
       'Sistema', p.fecha
FROM pedido p
WHERE NOT EXISTS (
    SELECT 1 FROM historial_estado_pedido h WHERE h.id_pedido = p.id_pedido
);

-- ===================== USUARIOS DE PRUEBA =====================

SET @rol_super = (SELECT id_rol FROM rol WHERE nombre = 'Superadministrador' LIMIT 1);
SET @rol_admin = (SELECT id_rol FROM rol WHERE nombre = 'Administrador' LIMIT 1);
SET @rol_cliente = (SELECT id_rol FROM rol WHERE nombre = 'Cliente' LIMIT 1);
SET @id_empresa = (SELECT id_empresa FROM empresa WHERE correo = 'pejibayeraEste@correo.com' LIMIT 1);

-- Superadministrador
INSERT INTO usuario (id_empresa, id_rol, nombre, apellido, correo, password, telefono, estado)
VALUES (NULL, @rol_super, 'Super', 'Admin', 'superadmin@pejibaye.com',
        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '8888-1111', 1);

-- Administrador
INSERT INTO usuario (id_empresa, id_rol, nombre, apellido, correo, password, telefono, estado)
VALUES (@id_empresa, @rol_admin, 'Admin', 'Empresa', 'admin@pejibaye.com',
        '$2a$10$8K1p/a0dL1LXMIgoEDFrwOfMQbL4pYj2lZ3nN4oO5pP6qQ7rR8sT9u', '8888-2222', 1);

-- Cliente
INSERT INTO usuario (id_empresa, id_rol, nombre, apellido, correo, password, telefono, estado)
VALUES (NULL, @rol_cliente, 'Cliente', 'Prueba', 'cliente@pejibaye.com',
        '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', '8888-3333', 1);