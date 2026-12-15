package com.naturalnet.service;

import com.naturalnet.dto.MensajeResponse;
import com.naturalnet.exception.ResourceNotFoundException;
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
    public MensajeResponse guardar(ContactoRequest request) {
        MensajeContacto mensaje = new MensajeContacto(request.getNombre().strip(), request.getCorreo().strip(),
                request.getMensaje().strip());
        return MensajeResponse.desde(repository.save(mensaje));
    }

    public List<MensajeResponse> listar() {
        return repository.findAllByOrderByFechaDesc().stream().map(MensajeResponse::desde).toList();
    }

    @Transactional
    public void marcarLeido(Long id) {
        buscar(id).marcarLeido();
    }

    @Transactional
    public void borrar(Long id) {
        repository.delete(buscar(id));
    }

    private MensajeContacto buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Mensaje no encontrado"));
    }
}
