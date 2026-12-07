USE `pejibayera_del_este`;

-- Desactivar temporalmente la validación de llaves foráneas para evitar errores de orden
SET @OLD_FOREIGN_KEY_CHECKS = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- Tablas de detalle, historial, pagos, facturación y notificaciones
TRUNCATE TABLE `detalle_pedido`;
TRUNCATE TABLE `detalle_carrito`;
TRUNCATE TABLE `historial_estado_pedido`;
TRUNCATE TABLE `factura`;
TRUNCATE TABLE `pago`;
TRUNCATE TABLE `notificacion`;

-- Tablas transaccionales y de carrito
TRUNCATE TABLE `pedido`;
TRUNCATE TABLE `carrito`;

-- Tablas de catálogo y seguridad
TRUNCATE TABLE `producto`;
TRUNCATE TABLE `categoria`;
TRUNCATE TABLE `rol_permiso`;
TRUNCATE TABLE `usuario`;
TRUNCATE TABLE `permiso`;
TRUNCATE TABLE `rol`;
TRUNCATE TABLE `empresa`;
TRUNCATE TABLE `auditoria`;

-- Restaurar validación de llaves foráneas
SET FOREIGN_KEY_CHECKS = @OLD_FOREIGN_KEY_CHECKS;