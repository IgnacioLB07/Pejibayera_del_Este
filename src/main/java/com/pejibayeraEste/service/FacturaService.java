package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Factura;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.DetallePedido;

import com.pejibayeraEste.repository.FacturaRepository;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import com.pejibayeraEste.repository.DetallePedidoRepository;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;

import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FacturaService {

    private final FacturaRepository facturaRepository;
    private final PedidoRepository pedidoRepository;
    private final PagoRepository pagoRepository;
    private final DetallePedidoRepository detallePedidoRepository;

    private static final BigDecimal FACTOR_IVA
            = new BigDecimal("1.13");

    public FacturaService(
            FacturaRepository facturaRepository,
            PedidoRepository pedidoRepository,
            PagoRepository pagoRepository,
            DetallePedidoRepository detallePedidoRepository) {

        this.facturaRepository = facturaRepository;
        this.pedidoRepository = pedidoRepository;
        this.pagoRepository = pagoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
    }

    public Factura generarFactura(Integer idPedido) {

        // Bloquear el pedido evita que dos notificaciones simultáneas de Stripe
        // creen dos facturas para la misma compra.
        Pedido pedido = pedidoRepository.buscarPedidoParaActualizar(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pedido."));

        if (facturaRepository.existsByPedido_IdPedido(idPedido)) {
            return facturaRepository.findByPedido_IdPedido(idPedido).orElseThrow();
        }

        Pago pago = pagoRepository
                .findByPedido_IdPedido(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pedido no tiene un pago registrado."));

        if (pago.getEstado() != EstadoPago.APROBADO) {
            throw new IllegalStateException(
                    "No se puede generar una factura sin un pago aprobado.");
        }

        Factura factura = new Factura();

        factura.setPedido(pedido);
        factura.setTotal(pedido.getTotal());
        factura.setNumeroFactura("FAC-" + pedido.getIdPedido());
        factura.setEstado("Emitida");

        return facturaRepository.save(factura);
    }

    @Transactional(readOnly = true)
    public Factura buscarPorPedido(Integer idPedido) {
        return facturaRepository
                .findByPedido_IdPedido(idPedido)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public Factura buscarPorNumero(String numeroFactura) {
        return facturaRepository
                .findByNumeroFactura(numeroFactura)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura."));
    }

    @Transactional(readOnly = true)
    public List<Factura> listarFacturas() {
        return facturaRepository.findAllByOrderByFechaEmisionDesc();
    }

    @Transactional(readOnly = true)
    public List<Factura> listarFacturasPorUsuario(Integer idUsuario) {
        return facturaRepository
                .findByPedido_Usuario_IdUsuarioOrderByFechaEmisionDesc(idUsuario);
    }

    @Transactional(readOnly = true)
    public List<Factura> listarFacturasPorEmpresa(Integer idEmpresa) {
        return facturaRepository
                .findByPedido_Empresa_IdEmpresaOrderByFechaEmisionDesc(idEmpresa);
    }

    @Transactional(readOnly = true)
    public List<DetallePedido> listarDetallesFactura(Integer idPedido) {
        return detallePedidoRepository.findByPedido_IdPedido(idPedido);
    }

    @Transactional(readOnly = true)
    public byte[] generarPdf(Integer idPedido) {

        Factura factura = facturaRepository
                .findByPedido_IdPedido(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura."));

        List<DetallePedido> detalles
                = detallePedidoRepository.findByPedido_IdPedido(idPedido);

        BigDecimal total = factura.getTotal();

        // Extraer el IVA del precio que ya lo incluye.
        BigDecimal subtotalSinIva = total.divide(
                FACTOR_IVA, 2, RoundingMode.HALF_UP);

        BigDecimal ivaIncluido = total.subtract(subtotalSinIva);

        try (ByteArrayOutputStream salida
                = new ByteArrayOutputStream()) {

            Document documento = new Document(PageSize.A4);
            PdfWriter.getInstance(documento, salida);
            documento.open();

            Font titulo = new Font(Font.HELVETICA, 20, Font.BOLD);
            Font subtitulo = new Font(Font.HELVETICA, 12, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 10);

            Paragraph encabezado = new Paragraph(
                    "PEJIBAYERA DEL ESTE", titulo);
            encabezado.setAlignment(Element.ALIGN_CENTER);
            documento.add(encabezado);

            Paragraph nombreFactura = new Paragraph(
                    "FACTURA ELECTRONICA", subtitulo);
            nombreFactura.setAlignment(Element.ALIGN_CENTER);
            documento.add(nombreFactura);

            documento.add(new Paragraph(" "));

            documento.add(new Paragraph(
                    "Numero de factura: " + factura.getNumeroFactura(),
                    normal));

            documento.add(new Paragraph(
                    "Numero de pedido: "
                    + factura.getPedido().getIdPedido(),
                    normal));

            documento.add(new Paragraph(
                    "Fecha de emision: " + factura.getFechaEmision(),
                    normal));

            documento.add(new Paragraph(" "));

// Datos de la empresa
            documento.add(new Paragraph("DATOS DE LA EMPRESA", subtitulo));

            documento.add(new Paragraph(
                    "Empresa: " + factura.getPedido().getEmpresa().getNombre(),
                    normal));

            documento.add(new Paragraph(
                    "Correo: " + factura.getPedido().getEmpresa().getCorreo(),
                    normal));

            documento.add(new Paragraph(
                    "Telefono: " + factura.getPedido().getEmpresa().getTelefono(),
                    normal));

            documento.add(new Paragraph(
                    "Direccion: " + factura.getPedido().getEmpresa().getDireccion(),
                    normal));

            documento.add(new Paragraph(" "));

// Datos del cliente
            documento.add(new Paragraph("DATOS DEL CLIENTE", subtitulo));

            documento.add(new Paragraph(
                    "Nombre: "
                    + factura.getPedido().getUsuario().getNombre()
                    + " "
                    + factura.getPedido().getUsuario().getApellido(),
                    normal));

            documento.add(new Paragraph(
                    "Correo: " + factura.getPedido().getUsuario().getCorreo(),
                    normal));

            documento.add(new Paragraph(
                    "Telefono: " + factura.getPedido().getUsuario().getTelefono(),
                    normal));

            documento.add(new Paragraph(" "));

            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(4);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{4, 1, 2, 2});

            agregarCelda(tabla, "Producto", true);
            agregarCelda(tabla, "Cantidad", true);
            agregarCelda(tabla, "Precio unitario (IVA incl.)", true);
            agregarCelda(tabla, "Subtotal (IVA incl.)", true);

            for (DetallePedido detalle : detalles) {

                agregarCelda(tabla,
                        detalle.getProducto().getNombre(), false);

                agregarCelda(tabla,
                        String.valueOf(detalle.getCantidad()), false);

                agregarCelda(tabla,
                        formatoMoneda(detalle.getPrecioUnitario()), false);

                agregarCelda(tabla,
                        formatoMoneda(detalle.getSubtotal()), false);
            }

            documento.add(tabla);
            documento.add(new Paragraph(" "));

            Paragraph subtotal = new Paragraph(
                    "Subtotal sin IVA: "
                    + formatoMoneda(subtotalSinIva),
                    normal);
            subtotal.setAlignment(Element.ALIGN_RIGHT);
            documento.add(subtotal);

            Paragraph iva = new Paragraph(
                    "IVA incluido (13%): "
                    + formatoMoneda(ivaIncluido),
                    normal);
            iva.setAlignment(Element.ALIGN_RIGHT);
            documento.add(iva);

            Paragraph totalFinal = new Paragraph(
                    "TOTAL PAGADO: " + formatoMoneda(total),
                    subtitulo);
            totalFinal.setAlignment(Element.ALIGN_RIGHT);
            documento.add(totalFinal);

            documento.add(new Paragraph(" "));

            Paragraph pie = new Paragraph(
                    "Gracias por su compra.", normal);
            pie.setAlignment(Element.ALIGN_CENTER);
            documento.add(pie);

            documento.close();

            return salida.toByteArray();

        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException(
                    "No se pudo generar el PDF de la factura.", ex);
        }
    }

    public BigDecimal calcularSubtotalSinIva(BigDecimal total) {
        return total.divide(
                FACTOR_IVA,
                2,
                RoundingMode.HALF_UP
        );
    }

    public BigDecimal calcularIvaIncluido(BigDecimal total) {
        BigDecimal subtotal = calcularSubtotalSinIva(total);
        return total.subtract(subtotal);
    }

    private void agregarCelda(
            PdfPTable tabla, String contenido, boolean encabezado) {

        PdfPCell celda = new PdfPCell(new Phrase(contenido));
        celda.setPadding(7);

        if (encabezado) {
            celda.setHorizontalAlignment(Element.ALIGN_CENTER);
            celda.setBackgroundColor(
                    new java.awt.Color(230, 230, 230));
        }

        tabla.addCell(celda);
    }

    private String formatoMoneda(BigDecimal monto) {
        DecimalFormat formato = new DecimalFormat(
                "#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return "₡" + formato.format(monto);
    }
}
