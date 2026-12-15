package com.naturalnet.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.net.URI;
import java.util.UUID;

// Los filtros actúan antes de MVC. Por eso no delegamos estos errores al advice.
@Component
public class SecurityProblemHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {
    private final JsonMapper mapper;
    public SecurityProblemHandlers(JsonMapper mapper) { this.mapper = mapper; }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        write(response, 401, "Autenticación requerida", "Inicia sesión y envía un token válido y vigente.");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        write(response, 403, "Acceso denegado", "No tienes permiso para esta operación.");
    }

    private void write(HttpServletResponse response, int status, String title, String detail) throws IOException {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(org.springframework.http.HttpStatusCode.valueOf(status), detail);
        body.setTitle(title);
        body.setType(URI.create("about:blank"));
        body.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(mapper.writeValueAsString(body));
    }
}
