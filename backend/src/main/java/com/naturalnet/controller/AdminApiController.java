package com.naturalnet.controller;

import com.naturalnet.dto.EstadoVentaRequest;
import com.naturalnet.dto.MensajeResponse;
import com.naturalnet.dto.PersonalResponse;
import com.naturalnet.dto.ResumenAdminResponse;
import com.naturalnet.dto.VentaResponse;
import com.naturalnet.service.CuentaService;
import com.naturalnet.service.MensajeContactoService;
import com.naturalnet.service.OpinionService;
import com.naturalnet.service.ProductoService;
import com.naturalnet.service.VentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administración (rol ADMIN): panel, mensajes de soporte, personal y ventas. */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Administración")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Token ausente o inválido",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "Se requiere rol ADMIN",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class AdminApiController {

    private final ProductoService productoService;
    private final MensajeContactoService mensajeService;
    private final OpinionService opinionService;
    private final CuentaService cuentaService;
    private final VentaService ventaService;

    public AdminApiController(ProductoService productoService, MensajeContactoService mensajeService,
                              OpinionService opinionService, CuentaService cuentaService, VentaService ventaService) {
        this.productoService = productoService;
        this.mensajeService = mensajeService;
        this.opinionService = opinionService;
        this.cuentaService = cuentaService;
        this.ventaService = ventaService;
    }

    @GetMapping("/resumen")
    @Operation(summary = "Números del panel", description = "Productos, ventas, mensajes, opiniones, personal y clientes.")
    @ApiResponse(responseCode = "200", description = "Resumen", useReturnTypeSchema = true)
    public ResumenAdminResponse resumen() {
        List<MensajeResponse> mensajes = mensajeService.listar();
        long nuevos = mensajes.stream().filter(m -> !m.leido()).count();
        return new ResumenAdminResponse(productoService.cantidad(), productoService.categorias().size(),
                mensajes.size(), nuevos, opinionService.cantidad(), opinionService.promedio(),
                cuentaService.cantidadPersonal(), cuentaService.cantidadClientes(), ventaService.resumen());
    }

    @GetMapping("/mensajes")
    @Operation(summary = "Mensajes de soporte", description = "El más nuevo primero.")
    @ApiResponse(responseCode = "200", description = "Mensajes", useReturnTypeSchema = true)
    public List<MensajeResponse> mensajes() {
        return mensajeService.listar();
    }

    @PutMapping("/mensajes/{id}/leido")
    @Operation(summary = "Marcar un mensaje como leído")
    @ApiResponse(responseCode = "204", description = "Marcado", content = @Content)
    @ApiResponse(responseCode = "404", description = "El mensaje no existe",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> marcarLeido(@PathVariable("id") Long id) {
        mensajeService.marcarLeido(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/mensajes/{id}")
    @Operation(summary = "Borrar un mensaje")
    @ApiResponse(responseCode = "204", description = "Borrado", content = @Content)
    @ApiResponse(responseCode = "404", description = "El mensaje no existe",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> borrarMensaje(@PathVariable("id") Long id) {
        mensajeService.borrar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/personal")
    @Operation(summary = "Administradores", description = "Solo se ven: se agregan con INSERT en MySQL.")
    @ApiResponse(responseCode = "200", description = "Personal", useReturnTypeSchema = true)
    public List<PersonalResponse> personal() {
        return cuentaService.listarPersonal();
    }

    @GetMapping("/ventas")
    @Operation(summary = "Todas las ventas", description = "La más nueva primero, con sus productos.")
    @ApiResponse(responseCode = "200", description = "Ventas", useReturnTypeSchema = true)
    public List<VentaResponse> ventas() {
        return ventaService.todas();
    }

    @PutMapping("/ventas/{id}/estado")
    @Operation(summary = "Cambiar el estado de un pedido",
            description = "CANCELADA devuelve las unidades a las existencias y ya no se puede reabrir.")
    @ApiResponse(responseCode = "200", description = "Pedido actualizado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "El pedido no existe",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "El pedido está cancelado",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public VentaResponse cambiarEstado(@PathVariable("id") Long id, @Valid @RequestBody EstadoVentaRequest request) {
        return ventaService.cambiarEstado(id, request.estado());
    }
}
