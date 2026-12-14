package com.naturalnet.service;

import com.naturalnet.dto.ContactoRequest;
import com.naturalnet.entity.MensajeContacto;
import com.naturalnet.repository.MensajeContactoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MensajeContactoService {

    private final MensajeContactoRepository repository;

    public MensajeContactoService(MensajeContactoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void guardar(ContactoRequest request) {
        repository.save(new MensajeContacto(request.getNombre(), request.getCorreo(), request.getMensaje()));
    }

    public List<MensajeContacto> listar() {
        return repository.findAllByOrderByFechaDesc();
    }

    @Transactional
    public void marcarLeido(Long id) {
        repository.findById(id).ifPresent(MensajeContacto::marcarLeido);
    }

    public void borrar(Long id) {
        repository.deleteById(id);
    }
}
