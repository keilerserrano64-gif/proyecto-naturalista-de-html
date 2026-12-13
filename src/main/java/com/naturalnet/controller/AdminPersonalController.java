package com.naturalnet.controller;

import com.naturalnet.service.CuentaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Lista de administradores (tabla personal). Solo se ven aquí: para agregar o quitar
 * a alguien se hace directamente en la base de datos (ver sql/naturalnet.sql).
 */
@Controller
public class AdminPersonalController {

    private final CuentaService cuentas;

    public AdminPersonalController(CuentaService cuentas) {
        this.cuentas = cuentas;
    }

    @GetMapping("/admin/personal")
    public String listar(Model model) {
        model.addAttribute("personal", cuentas.listarPersonal());
        return "admin-personal";
    }
}
