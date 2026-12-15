package com.naturalnet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Foto de perfil nueva. La página la recorta y la reduce a 256×256 antes de enviarla,
 * así que pesa unos pocos KB; el límite evita que guarden imágenes enormes.
 */
public class FotoRequest {

    @NotBlank(message = "Elige una imagen.")
    @Size(max = 400_000, message = "La imagen es demasiado grande.")
    @Pattern(regexp = "^data:image/(jpeg|png|webp);base64,[A-Za-z0-9+/]+={0,2}$",
            message = "La foto debe ser una imagen JPG, PNG o WebP.")
    private String foto;

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }
}
