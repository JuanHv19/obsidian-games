package com.obsidiangames.config;

import com.obsidiangames.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UserDetailsService usuarios;

    public JwtAuthenticationFilter(JwtService jwt, UserDetailsService usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        boolean api = request.getRequestURI().startsWith(request.getContextPath() + "/api/");
        String token = obtenerToken(request, api);
        if (token != null) {
            try {
                var datos = jwt.validar(token);
                var usuario = usuarios.loadUserByUsername(datos.getSubject());
                boolean rolValido = usuario.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_" + datos.getClaimAsString("rol")));
                if (!rolValido || !usuario.isEnabled() || !usuario.isAccountNonLocked()) {
                    throw new JwtException("El usuario ya no tiene los permisos del token");
                }
                var auth = UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(auth);
                SecurityContextHolder.setContext(contexto);
            } catch (JwtException | AuthenticationException ex) {
                SecurityContextHolder.clearContext();
                if (api) {
                    response.setStatus(401);
                    response.setHeader("WWW-Authenticate", "Bearer error=\"invalid_token\"");
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"mensaje\":\"Token inválido o vencido\"}");
                    return;
                }
                jwt.borrarCookie(request, response);
            }
        }
        chain.doFilter(request, response);
    }

    private String obtenerToken(HttpServletRequest request, boolean api) {
        if (api) {
            String header = request.getHeader("Authorization");
            return header != null && header.startsWith("Bearer ") ? header.substring(7) : null;
        }
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (JwtService.COOKIE.equals(cookie.getName())) return cookie.getValue();
            }
        }
        return null;
    }
}
