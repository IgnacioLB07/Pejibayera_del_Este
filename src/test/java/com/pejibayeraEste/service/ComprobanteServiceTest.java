package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Empresa;
import com.pejibayeraEste.domain.EstadoPago;
import com.pejibayeraEste.domain.Pago;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.PagoRepository;
import com.pejibayeraEste.repository.PedidoRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComprobanteServiceTest {

    @Mock
    private JavaMailSender mailSender;
    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private PagoRepository pagoRepository;

    private ComprobanteService service;

    @BeforeEach
    void prepararServicio() {
        service = new ComprobanteService(mailSender, pedidoRepository, pagoRepository,
                "tienda@pruebas.com");
    }

    @Test
    void noMarcaComprobanteComoEnviadoCuandoFallaElCorreo() throws Exception {
        Usuario cliente = new Usuario();
        cliente.setCorreo("cliente@pruebas.com");

        Empresa empresa = new Empresa();
        empresa.setNombre("Pejibayera de prueba");

        Pedido pedido = new Pedido();
        pedido.setIdPedido(80);
        pedido.setEstado("Confirmado");
        pedido.setTotal(new BigDecimal("1500.00"));
        pedido.setUsuario(cliente);
        pedido.setEmpresa(empresa);

        Pago pago = new Pago();
        pago.setEstado(EstadoPago.APROBADO);
        pago.setComprobanteEnviado(false);

        MimeMessage mensaje = new MimeMessage(Session.getInstance(new Properties()));
        when(pagoRepository.buscarPorPedidoParaActualizar(80)).thenReturn(Optional.of(pago));
        when(pedidoRepository.findById(80)).thenReturn(Optional.of(pedido));
        when(mailSender.createMimeMessage()).thenReturn(mensaje);
        doThrow(new MailSendException("SMTP no disponible")).when(mailSender).send(mensaje);

        assertThrows(MailSendException.class, () -> service.enviarComprobante(80));

        assertFalse(Boolean.TRUE.equals(pago.getComprobanteEnviado()));
        verify(pagoRepository, never()).save(pago);
    }
}
