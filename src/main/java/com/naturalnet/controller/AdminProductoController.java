package com.naturalnet.controller;

import com.naturalnet.model.Categoria;
import com.naturalnet.model.Producto;
import com.naturalnet.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * Administración de productos: lista, crear, editar y borrar.
 * Por ahora no tiene login (ver el documento de reparto).
 */
@Controller
public class AdminProductoController {

    private final ProductoService productoService;

    public AdminProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    /** Solo se aceptan estos campos del formulario; la categoría llega como su id. */
    @InitBinder("producto")
    void camposDelFormulario(WebDataBinder binder) {
        binder.setAllowedFields("id", "nombre", "descripcion", "imagen", "categoria.id");
    }

    @GetMapping("/admin/productos")
    public String lista(Model model) {
        model.addAttribute("productos", productoService.todosPorCategoria());
        return "admin-productos";
    }

    @GetMapping("/admin/productos/nuevo")
    public String nuevo(Model model) {
        Producto producto = new Producto();
        producto.setCategoria(new Categoria());
        return formulario(producto, model);
    }

    @GetMapping("/admin/productos/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        Optional<Producto> producto = productoService.buscarPorId(id);
        if (producto.isEmpty()) {
            redirect.addFlashAttribute("avisoError", "Ese producto no existe.");
            return "redirect:/admin/productos";
        }
        return formulario(producto.get(), model);
    }

    @PostMapping("/admin/productos/guardar")
    public String guardar(@Valid @ModelAttribute("producto") Producto producto, BindingResult errores,
                          Model model, RedirectAttributes redirect) {
        if (producto.getId() != null && !productoService.existe(producto.getId())) {
            redirect.addFlashAttribute("avisoError", "Ese producto ya no existe.");
            return "redirect:/admin/productos";
        }

        Long categoriaId = producto.getCategoria() == null ? null : producto.getCategoria().getId();
        Optional<Categoria> categoria = productoService.categoriaPorId(categoriaId);
        if (categoria.isPresent()) {
            producto.setCategoria(categoria.get());
        } else {
            errores.rejectValue("categoria", "categoria.requerida", "Elige una categoría.");
        }

        if (errores.hasErrors()) {
            if (producto.getCategoria() == null) {
                producto.setCategoria(new Categoria());
            }
            return formulario(producto, model);
        }

        productoService.guardar(producto);
        redirect.addFlashAttribute("aviso", "Producto guardado");
        return "redirect:/admin/productos";
    }

    @PostMapping("/admin/productos/{id}/borrar")
    public String borrar(@PathVariable Long id, RedirectAttributes redirect) {
        if (productoService.existe(id)) {
            productoService.borrar(id);
            redirect.addFlashAttribute("aviso", "Producto borrado");
        } else {
            redirect.addFlashAttribute("avisoError", "Ese producto ya no existe.");
        }
        return "redirect:/admin/productos";
    }

    private String formulario(Producto producto, Model model) {
        model.addAttribute("producto", producto);
        model.addAttribute("categorias", productoService.categorias());
        model.addAttribute("titulo", producto.getId() == null ? "Nuevo producto" : "Editar producto");
        return "admin-producto-form";
    }
}
