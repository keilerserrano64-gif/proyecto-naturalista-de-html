package com.naturalnet.controller;

import com.naturalnet.dto.ProductoRequest;
import com.naturalnet.exception.ResourceNotFoundException;
import com.naturalnet.service.ProductoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Administración de productos (solo personal): lista, crear, editar y borrar.
 * El formulario llega como ProductoRequest (DTO); el servicio lo convierte en la entidad.
 */
@Controller
@RequestMapping("/admin/productos")
public class AdminProductoController {

    private final ProductoService productoService;

    public AdminProductoController(ProductoService productoService) {
        this.productoService = productoService;
    }

    @GetMapping
    public String lista(Model model) {
        model.addAttribute("productos", productoService.todosPorCategoria());
        return "admin-productos";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        return formulario(new ProductoRequest(), null, model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            return formulario(productoService.paraEditar(id), id, model);
        } catch (ResourceNotFoundException e) {
            redirect.addFlashAttribute("avisoError", "Ese producto no existe.");
            return "redirect:/admin/productos";
        }
    }

    /** Crear: POST /admin/productos */
    @PostMapping
    public String crear(@Valid @ModelAttribute("producto") ProductoRequest producto, BindingResult errores,
                        Model model, RedirectAttributes redirect) {
        revisarCategoria(producto, errores);
        if (errores.hasErrors()) {
            return formulario(producto, null, model);
        }
        productoService.crear(producto);
        redirect.addFlashAttribute("aviso", "Producto guardado");
        return "redirect:/admin/productos";
    }

    /** Editar: POST /admin/productos/{id} (los formularios HTML solo envían GET y POST). */
    @PostMapping("/{id}")
    public String actualizar(@PathVariable Long id, @Valid @ModelAttribute("producto") ProductoRequest producto,
                             BindingResult errores, Model model, RedirectAttributes redirect) {
        revisarCategoria(producto, errores);
        if (errores.hasErrors()) {
            return formulario(producto, id, model);
        }
        try {
            productoService.actualizar(id, producto);
            redirect.addFlashAttribute("aviso", "Producto guardado");
        } catch (ResourceNotFoundException e) {
            redirect.addFlashAttribute("avisoError", "Ese producto ya no existe.");
        }
        return "redirect:/admin/productos";
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            productoService.borrar(id);
            redirect.addFlashAttribute("aviso", "Producto borrado");
        } catch (ResourceNotFoundException e) {
            redirect.addFlashAttribute("avisoError", "Ese producto ya no existe.");
        }
        return "redirect:/admin/productos";
    }

    /** Si eligieron una categoría que no existe, se avisa en el mismo campo del formulario. */
    private void revisarCategoria(ProductoRequest producto, BindingResult errores) {
        if (!errores.hasFieldErrors("categoriaId") && !productoService.existeCategoriaId(producto.getCategoriaId())) {
            errores.rejectValue("categoriaId", "categoria.requerida", "Elige una categoría.");
        }
    }

    /** @param id null al crear; el id del producto al editar (decide a dónde se envía el formulario) */
    private String formulario(ProductoRequest producto, Long id, Model model) {
        model.addAttribute("producto", producto);
        model.addAttribute("productoId", id);
        model.addAttribute("categorias", productoService.categorias());
        model.addAttribute("titulo", id == null ? "Nuevo producto" : "Editar producto");
        return "admin-producto-form";
    }
}
