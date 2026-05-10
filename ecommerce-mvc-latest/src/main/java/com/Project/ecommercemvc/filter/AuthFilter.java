package com.omar.ecommercemvc.filter;

import com.omar.ecommercemvc.util.JwtUtil;
import com.omar.ecommercemvc.util.ResponseUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebFilter({"/api/cart/*", "/api/orders/*", "/api/payments/*",
        "/api/products/*", "/api/categories/*", "/api/auth"})
public class AuthFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if (isPublicEndpoint(path, method)) {
            chain.doFilter(request, response);
            return;
        }

        String token = extractToken(request);
        if (token == null) {
            ResponseUtil.sendUnauthorized(response, "Missing or invalid authorization token");
            return;
        }

        Claims claims = JwtUtil.validateToken(token);
        if (claims == null) {
            ResponseUtil.sendUnauthorized(response, "Invalid or expired token");
            return;
        }

        Long userId = Long.parseLong(claims.getSubject());
        String email = (String) claims.get("email");
        String role = (String) claims.get("role");

        request.setAttribute("userId", userId);
        request.setAttribute("userEmail", email);
        request.setAttribute("userRole", role);

        chain.doFilter(request, response);
    }

    private boolean isPublicEndpoint(String path, String method) {
        if (path.endsWith("/api/auth/register") && "POST".equals(method)) return true;
        if (path.endsWith("/api/auth/login") && "POST".equals(method)) return true;
        if (path.matches(".*/api/products/?$") && "GET".equals(method)) return true;
        if (path.matches(".*/api/products/\\d+$") && "GET".equals(method)) return true;
        if (path.matches(".*/api/categories/?$") && "GET".equals(method)) return true;
        if (path.matches(".*/api/categories/\\d+$") && "GET".equals(method)) return true;
        return false;
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        return null;
    }
}
