package com.naturalnet.security;

import com.naturalnet.config.SecurityConfig;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Como JwtKeyTest del curso: la clave HS256 es el texto en UTF-8, de al menos 32 bytes.
class JwtKeyTest {
    private final SecurityConfig config = new SecurityConfig();

    @Test
    void usaElTextoTalCualSinBase64() {
        String secreto = "secret-key-naturalnet-tienda-naturista";
        var llave = config.jwtKey(secreto);
        assertArrayEquals(secreto.getBytes(StandardCharsets.UTF_8), llave.getEncoded());
        assertEquals("HmacSHA256", llave.getAlgorithm());
    }

    @Test
    void rechazaClavesCortasOVacias() {
        for (String secreto : new String[]{"naturalnet", "", " ".repeat(32), "a".repeat(31)}) {
            var error = assertThrows(IllegalArgumentException.class, () -> config.jwtKey(secreto));
            assertTrue(error.getMessage().contains("32 bytes UTF-8"));
        }
    }
}
