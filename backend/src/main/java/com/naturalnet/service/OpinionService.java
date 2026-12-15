package com.naturalnet.service;

import com.naturalnet.dto.OpinionResponse;
import com.naturalnet.exception.ResourceNotFoundException;
import com.naturalnet.dto.OpinionRequest;
import com.naturalnet.entity.Opinion;
import com.naturalnet.repository.OpinionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OpinionService {

    private final OpinionRepository repository;

    public OpinionService(OpinionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OpinionResponse guardar(OpinionRequest request) {
        // Conversión DTO -> entidad; la fecha la pone la entidad al guardarse (@PrePersist).
        Opinion opinion = new Opinion(request.getNombre().strip(), request.getEstrellas(), request.getComentario().strip());
        return OpinionResponse.desde(repository.save(opinion));
    }

    public List<OpinionResponse> listar() {
        return repository.findAllByOrderByFechaDescIdDesc().stream().map(OpinionResponse::desde).toList();
    }

    @Transactional
    public void borrar(Long id) {
        repository.delete(repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opinión no encontrada")));
    }

    public long cantidad() {
        return repository.count();
    }

    /** Promedio de estrellas redondeado a 1 decimal (4.3), o 0 si no hay opiniones. */
    public double promedio() {
        Double promedio = repository.promedio();
        if (promedio == null) {
            return 0;
        }
        return Math.round(promedio * 10) / 10.0;
    }
}
