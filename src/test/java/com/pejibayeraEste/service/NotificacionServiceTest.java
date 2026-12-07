package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Notificacion;
import com.pejibayeraEste.domain.Pedido;
import com.pejibayeraEste.domain.Usuario;
import com.pejibayeraEste.repository.NotificacionRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.TemplateEngine;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

    @Mock
    private NotificacionRepository notificacionRepository;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private TemplateEngine templateEngine;

    private NotificacionService service;

    @BeforeEach
    void prepararServicio() {
        service = new NotificacionService(
                notificacionRepository, mailSender, templateEngine, "");
    }

    @Test
    void registraAvisoEnLaPlataformaSiLaPreferenciaEstaActiva() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(4);
        usuario.setNombre("Ana");
        usuario.setCorreo("ana@example.com");
        usuario.setRecibirNotificacionesPlataforma(true);
        usuario.setRecibirNotificacionesCorreo(false);

        Pedido pedido = new Pedido();
        pedido.setIdPedido(25);
        pedido.setUsuario(usuario);
        pedido.setEstado("Confirmado");

        service.notificarCambioEstado(pedido, "Pendiente", "Confirmado", null);

        verify(notificacionRepository).save(any(Notificacion.class));
        verify(mailSender, never()).send(any(jakarta.mail.internet.MimeMessage.class));
    }

    @Test
    void noRegistraAvisoEnBandejaSiLaPreferenciaEstaDesactivada() {
        Usuario usuario = new Usuario();
        usuario.setIdUsuario(4);
        usuario.setNombre("Ana");
        usuario.setCorreo("ana@example.com");
        usuario.setRecibirNotificacionesPlataforma(false);
        usuario.setRecibirNotificacionesCorreo(false);

        Pedido pedido = new Pedido();
        pedido.setIdPedido(25);
        pedido.setUsuario(usuario);

        service.notificarCambioEstado(pedido, "Pendiente", "Enviado", null);

        verify(notificacionRepository, never()).save(any(Notificacion.class));
    }

    @Test
    void soloPermiteCambiarLecturaDeNotificacionesPropias() {
        when(notificacionRepository.findByIdNotificacionAndUsuario_IdUsuario(8, 4))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.cambiarEstadoLectura(8, 4, true));
        verify(notificacionRepository, never()).save(any(Notificacion.class));
    }
}
