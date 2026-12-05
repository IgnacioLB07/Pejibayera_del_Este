package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Auditoria;
import com.pejibayeraEste.repository.AuditoriaRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    @Transactional
    public void registrar(String usuario, String accion, String detalle, String ip) {
        Auditoria log = new Auditoria();
        log.setUsuario(usuario);
        log.setAccion(accion);
        log.setDetalle(detalle);
        log.setIp(ip);
        log.setFecha(LocalDateTime.now());
        auditoriaRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<Auditoria> listarTodo() {
        return auditoriaRepository.findAllByOrderByFechaDesc();
    }
}