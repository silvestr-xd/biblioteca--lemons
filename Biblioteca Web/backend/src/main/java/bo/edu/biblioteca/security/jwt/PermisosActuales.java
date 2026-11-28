package bo.edu.biblioteca.security.jwt;
import bo.edu.biblioteca.dto.response.ApiResponse;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

// Revalida revocación y permisos después de verificar la firma JWT.
public class PermisosActuales extends OncePerRequestFilter {
    private final JwtTokens tokens;
    public PermisosActuales(JwtTokens tokens) { this.tokens=tokens; }

    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken authentication) {
            var jwt = authentication.getToken();
            if (!tokens.vigente(jwt)) {
                SecurityContextHolder.clearContext();
                ApiResponse.error(response,401,"La sesión terminó. Vuelve a ingresar.");
                return;
            }

        }
        chain.doFilter(request, response);
    }
}
