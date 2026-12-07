USE `pejibayera_del_este`;

SET @OLD_FOREIGN_KEY_CHECKS = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- -----------------------------------------------------
-- 1. Limpieza de tablas (se conservan rol y rol_permiso)
-- -----------------------------------------------------
TRUNCATE TABLE `detalle_pedido`;
TRUNCATE TABLE `detalle_carrito`;
TRUNCATE TABLE `historial_estado_pedido`;
TRUNCATE TABLE `factura`;
TRUNCATE TABLE `pago`;
TRUNCATE TABLE `notificacion`;
TRUNCATE TABLE `pedido`;
TRUNCATE TABLE `carrito`;
TRUNCATE TABLE `producto`;
TRUNCATE TABLE `categoria`;
-- TRUNCATE TABLE `rol_permiso`;
TRUNCATE TABLE `usuario`;
TRUNCATE TABLE `permiso`;
-- TRUNCATE TABLE `rol`;
TRUNCATE TABLE `empresa`;
TRUNCATE TABLE `auditoria`;

-- -----------------------------------------------------
-- 2. Poblado de datos (mínimo 5 registros por tabla)
-- -----------------------------------------------------

-- Rol
INSERT IGNORE INTO rol (nombre, descripcion) VALUES
('Superadministrador', 'Administra toda la plataforma'),
('Administrador', 'Administra una empresa'),
('Cliente', 'Realiza compras y consulta pedidos');

-- Permiso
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

-- Relación rol_permiso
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

-- Empresas
INSERT INTO `empresa` (`id_empresa`, `nombre`, `descripcion`, `correo`, `telefono`, `direccion`, `estado`) VALUES
(1, 'Pejibayera del Este S.A.', 'Producción y comercialización de pejibaye y derivados', 'contacto@pejibayeradeleste.cr', '2551-1020', 'Paraíso, Cartago', 1),
(2, 'Finca El Pejibayal', 'Cultivo de pejibaye fresco de temporada', 'ventas@elpejibayal.cr', '2552-3344', 'Turrialba, Cartago', 1),
(3, 'Agroindustrias del Este', 'Procesamiento de harinas, cremas y conservas', 'info@agroindustriaseste.cr', '2273-8899', 'Curridabat, San José', 1),
(4, 'Distribuidora Cartago Verde', 'Distribución mayorista de productos agrícolas', 'pedidos@cartagoverde.cr', '2591-4455', 'Cartago Centro', 1),
(5, 'Sabores de la Zona', 'Tienda gourmet de especialidades regionales', 'hola@saboresdelazona.cr', '2253-7711', 'Tres Ríos, La Unión', 1);

-- Usuarios (passwords hasheadas con bcrypt)
INSERT INTO `usuario` (`id_usuario`, `id_empresa`, `id_rol`, `nombre`, `apellido`, `correo`, `password`, `telefono`, `estado`, `fecha_registro`, `recibir_notificaciones_plataforma`, `recibir_notificaciones_correo`) VALUES
(1, 1, 1, 'Ignacio', 'Leitón', 'leitonignacio07@gmail.com', '$2b$12$K9mP4xR2vL8nQ6wT1yZ3e.hB5cD7fG9jK1mN3pQ5rS7tU9vW1xY3z', '8800-0707', 1, '2026-01-10 08:00:00', 1, 1),
(2, 1, 2, 'Valeria', 'Mora Rojas', 'vmora@pejibayeradeleste.cr', '$2b$12$A1bC2dE3fG4hI5jK6lM7n.oP8qR9sT0uV1wX2yZ3aB4cD5eF6gH7i', '8812-3456', 1, '2026-01-15 09:15:00', 1, 1),
(3, 1, 3, 'Carlos', 'Jiménez Solís', 'cjimenez@pejibayeradeleste.cr', '$2b$12$Q1wE2rT3yU4iO5pA6sD7f.gH8jK9lZ0xC1vB2nM3qW4eR5tY6uI7o', '8722-9911', 1, '2026-02-01 10:30:00', 1, 0),
(4, 2, 3, 'Sofía', 'Chaves Brenes', 'schaves@elpejibayal.cr', '$2b$12$Z9xC8vB7nM6lK5jH4gF3d.sA2pO1iU0yT9rE8wQ7aS6dF5gH4jK3l', '8645-1290', 1, '2026-02-12 11:00:00', 1, 1),
(5, 3, 3, 'Andrés', 'Vargas Castro', 'avargas@correo.cr', '$2b$12$M1nB2vC3xZ4lK5jH6gF7d.sA8pO9iU0yT1rE2wQ3aS4dF5gH6jK7l', '8530-4421', 1, '2026-03-03 14:20:00', 1, 1),
(6, 4, 3, 'María', 'Picado Núñez', 'mpicado@correo.cr', '$2b$12$P0oI9uY8tR7eW6qA5sD4f.gH3jK2lZ1xC0vB9nM8lK7jH6gF5d4s', '8499-6610', 1, '2026-03-18 16:45:00', 0, 1);

-- Categorías
INSERT INTO `categoria` (`id_categoria`, `id_empresa`, `nombre`, `descripcion`) VALUES
(1, 1, 'Pejibaye Fresco y Cocido', 'Racimos y bolsas de pejibaye seleccionado'),
(2, 1, 'Derivados y Harinas', 'Harina de pejibaye, hojuelas y snacks'),
(3, 3, 'Salsas y Cremas', 'Cremas untables y aderezos artesanales'),
(4, 2, 'Cosecha de Temporada', 'Lotes frescos directos de finca'),
(5, 4, 'Presentaciones Mayoristas', 'Sacos y cajas para comercio y restaurantes');

-- Productos
INSERT INTO `producto` (`id_producto`, `id_empresa`, `id_categoria`, `nombre`, `descripcion`, `precio`, `stock`, `imagen`, `estado`) VALUES
(1, 1, 1, 'Pejibaye cocido bolsa 1 kg', 'Pejibaye cocido listo para consumir', 2400.00, 120, 'https://ejemplo.cr/img/pejibaye-1kg.jpg', 1),
(2, 1, 1, 'Pejibaye cocido con sal 1 kg', 'Sazonado suave con sal marina', 2500.00, 95, 'https://ejemplo.cr/img/pejibaye-sal.jpg', 1),
(3, 1, 2, 'Harina de pejibaye 500 g', 'Harina fina ideal para repostería y panadería', 4200.00, 60, 'https://ejemplo.cr/img/harina-pejibaye.jpg', 1),
(4, 3, 3, 'Crema de pejibaye 350 g', 'Crema artesanal para acompañar panes y carnes', 3800.00, 75, 'https://ejemplo.cr/img/crema-pejibaye.jpg', 1),
(5, 2, 4, 'Pejibaye fresco finca 2 kg', 'Cosecha reciente de zona alta', 3600.00, 80, 'https://ejemplo.cr/img/finca-2kg.jpg', 1),
(6, 4, 5, 'Caja mayorista pejibaye 10 kg', 'Formato para restaurantes y verdulerías', 21000.00, 30, 'https://ejemplo.cr/img/caja-10kg.jpg', 1);

-- Carritos (1 por usuario debido al índice único en id_usuario)
INSERT INTO `carrito` (`id_carrito`, `id_usuario`, `fecha_creacion`, `estado`) VALUES
(1, 2, '2026-04-01 09:00:00', 'Activo'),
(2, 3, '2026-04-02 10:15:00', 'Activo'),
(3, 4, '2026-04-03 11:30:00', 'Convertido'),
(4, 5, '2026-04-04 15:45:00', 'Activo'),
(5, 6, '2026-04-05 17:10:00', 'Convertido');

-- Detalle de carrito
INSERT INTO `detalle_carrito` (`id_detalle`, `id_carrito`, `id_producto`, `cantidad`, `precio`) VALUES
(1, 1, 1, 5, 2400.00),
(2, 1, 3, 2, 4200.00),
(3, 2, 2, 4, 2500.00),
(4, 3, 4, 3, 3800.00),
(5, 4, 5, 2, 3600.00),
(6, 5, 6, 1, 21000.00);

-- Pedidos
INSERT INTO `pedido` (`id_pedido`, `id_usuario`, `id_empresa`, `fecha`, `total`, `estado`) VALUES
(1, 5, 1, '2026-04-06 09:20:00', 24000.00, 'Completado'),
(2, 6, 1, '2026-04-07 11:05:00', 25000.00, 'Completado'),
(3, 5, 3, '2026-04-08 13:40:00', 11400.00, 'En preparacion'),
(4, 6, 2, '2026-04-09 15:10:00', 14400.00, 'Pendiente'),
(5, 3, 4, '2026-04-10 08:50:00', 42000.00, 'Completado');

-- Detalle de pedidos
INSERT INTO `detalle_pedido` (`id_detalle`, `id_pedido`, `id_producto`, `cantidad`, `precio_unitario`, `subtotal`) VALUES
(1, 1, 1, 10, 2400.00, 24000.00),
(2, 2, 2, 10, 2500.00, 25000.00),
(3, 3, 4, 3, 3800.00, 11400.00),
(4, 4, 5, 4, 3600.00, 14400.00),
(5, 5, 6, 2, 21000.00, 42000.00);

-- Facturas (id_pedido es único)
INSERT INTO `factura` (`id_factura`, `numero_factura`, `id_pedido`, `total`, `fecha_emision`, `estado`) VALUES
(1, 'FAC-2026-0001', 1, 24000.00, '2026-04-06 09:25:00', 'Emitida'),
(2, 'FAC-2026-0002', 2, 25000.00, '2026-04-07 11:10:00', 'Emitida'),
(3, 'FAC-2026-0003', 3, 11400.00, '2026-04-08 13:45:00', 'Emitida'),
(4, 'FAC-2026-0004', 4, 14400.00, '2026-04-09 15:15:00', 'Pendiente'),
(5, 'FAC-2026-0005', 5, 42000.00, '2026-04-10 08:55:00', 'Emitida');

-- Historial de estados de pedido
INSERT INTO `historial_estado_pedido` (`id_historial`, `id_pedido`, `estado_anterior`, `estado_nuevo`, `motivo`, `usuario_responsable`, `fecha_cambio`) VALUES
(1, 1, NULL, 'Pendiente', 'Pedido creado por cliente', 'avargas@correo.cr', '2026-04-06 09:20:00'),
(2, 1, 'Pendiente', 'Completado', 'Pago validado y entrega confirmada', 'cjimenez@pejibayeradeleste.cr', '2026-04-06 12:00:00'),
(3, 2, NULL, 'Pendiente', 'Pedido creado por cliente', 'mpicado@correo.cr', '2026-04-07 11:05:00'),
(4, 2, 'Pendiente', 'Completado', 'Pedido entregado', 'cjimenez@pejibayeradeleste.cr', '2026-04-07 16:30:00'),
(5, 3, NULL, 'Pendiente', 'Pedido registrado', 'avargas@correo.cr', '2026-04-08 13:40:00'),
(6, 3, 'Pendiente', 'En preparacion', 'Empaque en proceso', 'vmora@pejibayeradeleste.cr', '2026-04-08 14:10:00');

-- Notificaciones
INSERT INTO `notificacion` (`id_notificacion`, `id_usuario`, `id_pedido`, `tipo`, `titulo`, `mensaje`, `fecha_creacion`, `leida`) VALUES
(1, 5, 1, 'PEDIDO', 'Pedido completado', 'Tu pedido #1 fue completado con éxito.', '2026-04-06 12:01:00', 1),
(2, 6, 2, 'FACTURA', 'Factura emitida', 'Se emitió la factura FAC-2026-0002 para tu pedido #2.', '2026-04-07 11:11:00', 1),
(3, 5, 3, 'PEDIDO', 'Pedido en preparación', 'Estamos preparando tu pedido #3.', '2026-04-08 14:11:00', 0),
(4, 6, 4, 'PAGO', 'Pago pendiente', 'El pedido #4 está pendiente de confirmación de pago.', '2026-04-09 15:16:00', 0),
(5, 1, 5, 'SISTEMA', 'Nuevo pedido mayorista', 'Se registró el pedido #5 por 42,000.00.', '2026-04-10 08:52:00', 0);

-- Pagos (id_pedido es único)
INSERT INTO `pago` (`id_pago`, `id_pedido`, `metodo_pago`, `monto`, `estado`, `referencia_transaccion`, `fecha_pago`, `fecha_creacion`, `comprobante_enviado`) VALUES
(1, 1, 'SINPE Móvil', 24000.00, 'PAGADO', 'SINPE-8801-9001', '2026-04-06 09:22:00', '2026-04-06 09:20:00', 1),
(2, 2, 'Transferencia', 25000.00, 'PAGADO', 'TRF-4450-1120', '2026-04-07 11:08:00', '2026-04-07 11:05:00', 1),
(3, 3, 'Tarjeta', 11400.00, 'PAGADO', 'POS-9981-3302', '2026-04-08 13:42:00', '2026-04-08 13:40:00', 1),
(4, 4, 'SINPE Móvil', 14400.00, 'PENDIENTE', NULL, NULL, '2026-04-09 15:10:00', 0),
(5, 5, 'Transferencia', 42000.00, 'PAGADO', 'TRF-7712-6509', '2026-04-10 08:53:00', '2026-04-10 08:50:00', 1);

-- Auditoría
INSERT INTO `auditoria` (`id_auditoria`, `id_empresa`, `usuario`, `accion`, `detalle`, `fecha`, `ip`) VALUES
(1, 1, 'leitonignacio07@gmail.com', 'INICIO_SESION', 'Ingreso al panel SuperAdmin', '2026-04-06 08:00:00', '192.168.1.10'),
(2, 1, 'vmora@pejibayeradeleste.cr', 'CREAR_PRODUCTO', 'Registro de producto Pejibaye cocido bolsa 1 kg', '2026-04-06 08:30:00', '192.168.1.15'),
(3, 1, 'cjimenez@pejibayeradeleste.cr', 'ACTUALIZAR_PEDIDO', 'Cambio de estado a Completado en pedido #1', '2026-04-06 12:00:00', '192.168.1.22'),
(4, 3, 'avargas@correo.cr', 'CREAR_PEDIDO', 'Creación de pedido #3', '2026-04-08 13:40:00', '10.0.0.45'),
(5, 4, 'mpicado@correo.cr', 'ACTUALIZAR_PERFIL', 'Actualización de preferencias de notificación', '2026-04-09 10:12:00', '10.0.0.58');

SET FOREIGN_KEY_CHECKS = @OLD_FOREIGN_KEY_CHECKS;