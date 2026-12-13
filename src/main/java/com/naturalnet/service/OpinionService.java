package com.naturalnet.service;

import com.naturalnet.model.Opinion;
import com.naturalnet.repository.OpinionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OpinionService {

    private final OpinionRepository repository;

    public OpinionService(OpinionRepository repository) {
        this.repository = repository;
    }

    public void guardar(Opinion opinion) {
        repository.save(opinion);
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
