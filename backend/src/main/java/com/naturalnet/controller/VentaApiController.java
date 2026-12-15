package com.naturalnet.controller;

import com.naturalnet.dto.CompraRequest;
import com.naturalnet.dto.ValidationProblemDetail;
import com.naturalnet.dto.VentaResponse;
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
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Compras del cliente (rol CLIENTE): pagar el carrito, ver sus pedidos y cancelar uno pendiente. */
@RestController
@RequestMapping("/api/ventas")
@Tag(name = "Compras")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "401", description = "Token ausente o inválido",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@ApiResponse(responseCode = "403", description = "Se requiere rol CLIENTE",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class VentaApiController {

    private final VentaService ventaService;

    public VentaApiController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @PostMapping
    @Operation(summary = "Comprar", description = "Recibe los productos del carrito, la dirección, el teléfono y la forma de pago. "
            + "Los precios salen de la base de datos. Descuenta existencias en una sola transacción.")
    @ApiResponse(responseCode = "201", description = "Pedido creado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Campos inválidos",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Un producto no existe o no alcanzan las unidades",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<VentaResponse> comprar(Authentication authentication, @Valid @RequestBody CompraRequest request) {
        VentaResponse venta = ventaService.comprar(authentication.getName(), request);
        return ResponseEntity.created(URI.create("/api/ventas/mias")).body(venta);
    }

    @GetMapping("/mias")
    @Operation(summary = "Mis compras", description = "Los pedidos del cliente del token, el más nuevo primero.")
    @ApiResponse(responseCode = "200", description = "Pedidos", useReturnTypeSchema = true)
    public List<VentaResponse> misCompras(Authentication authentication) {
        return ventaService.misCompras(authentication.getName());
    }

    @PutMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar mi pedido", description = "Solo mientras está PENDIENTE. Las unidades vuelven a las existencias.")
    @ApiResponse(responseCode = "200", description = "Pedido cancelado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "El pedido no existe o es de otro cliente",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "El pedido ya salió",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public VentaResponse cancelar(Authentication authentication, @PathVariable("id") Long id) {
        return ventaService.cancelarDelCliente(id, authentication.getName());
    }
}
