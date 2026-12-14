package com.naturalnet.service;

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
    public void guardar(OpinionRequest request) {
        // Conversión DTO -> entidad; la fecha la pone la entidad al guardarse (@PrePersist).
        repository.save(new Opinion(request.getNombre(), request.getEstrellas(), request.getComentario()));
    }

    public List<Opinion> listar() {
        return repository.findAllByOrderByFechaDescIdDesc();
    }

    public void borrar(Long id) {
        repository.deleteById(id);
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
