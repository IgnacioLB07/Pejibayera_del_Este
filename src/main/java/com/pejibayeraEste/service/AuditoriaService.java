
package com.pejibayeraEste.service;

import com.pejibayeraEste.domain.Auditoria;
import com.pejibayeraEste.repository.AuditoriaRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    // Constructor para inyectar el repositorio
    public AuditoriaService(AuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    @Transactional
    public void registrar(String usuario, String accion, String detalle, String ip) {
        registrar(usuario, accion, detalle, ip, null);
    }

    @Transactional
    public void registrar(String usuario, String accion, String detalle,
            String ip, Integer idEmpresa) {

        Auditoria log = new Auditoria();

        log.setUsuario(usuario);
        log.setAccion(accion);
        log.setDetalle(detalle);
        log.setIp(ip);
        log.setIdEmpresa(idEmpresa);
        log.setFecha(LocalDateTime.now());

        auditoriaRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<Auditoria> listarTodo() {
        return auditoriaRepository.findAllByOrderByFechaDesc();
    }
}
